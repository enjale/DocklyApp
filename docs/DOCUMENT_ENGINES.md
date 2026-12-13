# Document engines

## Android PDF creation and preview

Android `PdfDocument` writes PDFs created by the page editor, and Android `PdfRenderer` displays a page at a time in the export preview. The PDF rendering and file operations run on worker threads.

## LibreOfficeKit conversion

Convert PDF uses LibreOfficeKit to open and export DOCX, XLSX, and PPTX without going through the lightweight OOXML renderer. The native worker runs in a private Android process. Dockly stages a temporary copy of the selected file in its cache, rejects unsupported or active-content Office packages, and passes the copy to LibreOfficeKit. It saves the native PDF in the cache, checks the result, and uses the existing Android preview and Storage Access Framework save flow. The app manifest has no Internet permission.

The integration uses the native libraries and runtime assets from [LibreOffice Viewer 26.2.7.3 published by F-Droid](https://f-droid.org/packages/org.documentfoundation.libreoffice/) for `arm64-v8a` and `x86_64`. The JNI classes match the bindings and exports of that release. Dockly does not include LibreOffice Viewer's activities, resources, or application code. Missing fonts may still affect layout. Password-protected, macro-enabled, and legacy binary Office files are outside this flow.

### Set up the local runtime

From the repository root, with Android SDK Build Tools 36.0.0 and Python 3.11 or newer installed:

```sh
python3 tools/provision-libreofficekit.py
```

The script downloads the two upstream artifacts, verifies pinned SHA-256 hashes and the F-Droid application signing certificate, and extracts the libraries, configuration, and fonts to the git-ignored `local-libreoffice/` directory. No engine resources are downloaded at app runtime. Set `ANDROID_SDK_ROOT` or pass `--apksigner` to locate the verification tool. Use `--apk-dir` with upstream files named `org.documentfoundation.libreoffice_135.apk` and `org.documentfoundation.libreoffice_133.apk` to provision offline.

After provisioning, Gradle includes the assets and libraries using the regular Android build. A checkout without the runtime still builds, and Convert PDF reports LibreOfficeKit as unavailable. There is no silent conversion with reduced fidelity.

### Maintenance and verification

The [LibreOffice Android build documentation](https://docs.libreoffice.org/android.html) describes upstream cross-compilation and deployment. When updating an engine release, verify the signed binaries, JNI signatures, Android ABI compatibility, runtime assets, source archives, and third-party component notices. LibreOffice documents its [MPL 2.0 and third-party licenses](https://www.libreoffice.org/licenses/). Attribution and source links are bundled as `assets/dockly-lok/NOTICE.txt`. Review the bundled components and fonts before distributing a public build.

Device verification is pending. Check cold and repeated conversions in airplane mode, compare DOCX page breaks, margins, tables and images, check XLSX print areas and PPTX slides, and measure initialization time and peak memory on the target phone. Use documents you own or test fixtures without active content.
