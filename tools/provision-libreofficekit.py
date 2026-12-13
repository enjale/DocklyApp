#!/usr/bin/env python3
"""Prepare the pinned LibreOffice runtime from F-Droid's signed viewer packages."""

import argparse
import hashlib
import os
from pathlib import Path, PurePosixPath
import shutil
import subprocess
import tempfile
import urllib.request
from zipfile import ZipFile


VERSION = "26.2.7.3"
SIGNER = "af71ba344cab259fa625f079ff520f511d17a372bb2e8fa27532791bd5fea8cb"
PACKAGES = {
    "arm64-v8a": (135, "e921bfb14170824572eb1e33643538803681226427948c245084f5e6356c3775"),
    "x86_64": (133, "4c1162398ce8d96ff9dad91165945892f7f57428f3a59a08085d9dd39c125469"),
}
ASSET_PREFIXES = ("assets/program/", "assets/share/", "assets/unpack/")
ROOT = Path(__file__).resolve().parent.parent
OUTPUT = ROOT / "local-libreoffice"


def verify(apk, digest, signer):
    with apk.open("rb") as stream:
        if hashlib.file_digest(stream, "sha256").hexdigest() != digest:
            raise ValueError(f"Unexpected SHA-256 for {apk.name}")
    result = subprocess.run(
        [str(signer), "verify", "--min-sdk-version", "26", "--verbose", "--print-certs", str(apk)],
        check=True,
        capture_output=True,
        text=True,
    ).stdout
    for required in (
        "Number of signers: 1",
        f"Signer #1 certificate SHA-256 digest: {SIGNER}",
        "Verified using v2 scheme (APK Signature Scheme v2): true",
    ):
        if required not in result.splitlines():
            raise ValueError(f"Unexpected signing information for {apk.name}")


def extract(apk, abi, destination, include_assets):
    with ZipFile(apk) as archive:
        for entry in archive.infolist():
            name = entry.filename
            if entry.is_dir():
                continue
            if name.startswith(f"lib/{abi}/") and name.endswith(".so"):
                path = PurePosixPath("jniLibs", abi, PurePosixPath(name).name)
            elif include_assets and name.startswith(ASSET_PREFIXES):
                path = PurePosixPath(name)
            else:
                continue
            if ".." in path.parts or "\\" in name:
                raise ValueError(f"Unexpected archive path: {name}")
            output = destination.joinpath(*path.parts)
            output.parent.mkdir(parents=True, exist_ok=True)
            with archive.open(entry) as source, output.open("xb") as target:
                shutil.copyfileobj(source, target)
    if not (destination / "jniLibs" / abi / "liblo-native-code.so").is_file():
        raise ValueError(f"Missing LibreOfficeKit library for {abi}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--apk-dir", type=Path, help="Use upstream APKs already saved under their F-Droid names")
    parser.add_argument("--apksigner", type=Path, default=(
        Path(os.environ.get("ANDROID_SDK_ROOT", os.environ.get("ANDROID_HOME", "")))
        / "build-tools/36.0.0/apksigner"
    ))
    args = parser.parse_args()
    if OUTPUT.exists():
        parser.error(f"{OUTPUT} already exists. Move it aside before provisioning again.")
    with tempfile.TemporaryDirectory(prefix=".dockly-lok-", dir=ROOT) as working:
        working = Path(working)
        runtime = working / "runtime"
        for abi, (version_code, digest) in PACKAGES.items():
            filename = f"org.documentfoundation.libreoffice_{version_code}.apk"
            if args.apk_dir:
                apk = args.apk_dir / filename
            else:
                apk = working / filename
                with urllib.request.urlopen(f"https://f-droid.org/repo/{filename}", timeout=120) as response:
                    with apk.open("wb") as destination:
                        shutil.copyfileobj(response, destination)
            verify(apk, digest, args.apksigner)
            extract(apk, abi, runtime, include_assets=abi == "arm64-v8a")
            print(f"Verified and extracted {abi}")
        notice_dir = runtime / "assets" / "dockly-lok"
        notice_dir.mkdir()
        (notice_dir / "version").write_text(VERSION + "\n", encoding="utf-8")
        shutil.copyfile(ROOT / "docs/libreofficekit-notice.txt", notice_dir / "NOTICE.txt")
        runtime.rename(OUTPUT)


if __name__ == "__main__":
    main()
