# Dockly

**All your documents. One app.**

Dockly is a native Android document viewer and PDF toolkit focused on private, offline work. The project is built with Kotlin and Jetpack Compose and aims to bring document viewing, file management, favorites, and PDF tools together in one application.

> **Development status:** Dockly is actively being built and is approximately **15% of the planned project vision**. This is a broad project estimate, not a measure of release readiness. There is no public APK or stable release yet.

## Current progress

- Native Android foundation with Kotlin and Jetpack Compose.
- Dockly visual system with Light, Dark, and Liquid Glass appearances, including a shared dock and reusable Compose components.
- Native Home, Files, Favorites, PDF Tools, and Settings screens. Files and Favorites still use sample content.
- Local document selection through Android Storage Access Framework.
- PDF viewing and in-app previews through Android `PdfRenderer`.
- **The mobile Create PDF workflow is complete.** It supports text formatting, images, shapes, links, page management, templates, portrait and landscape orientation, and two-finger editor zoom. The in-app preview saves through Dockly's folder browser. A dedicated portrait tablet layout is planned separately.
- Offline DOCX, XLSX, and PPTX to PDF conversion through LibreOfficeKit, with an in-app preview before saving.
- Separate document engine contracts for PDF and Office conversion.

## Not available yet

- General Office document viewing and editing, including DOC, XLS, and PPT.
- Persistent recent documents, favorites, and real file-library indexing.
- PDF compression, scanning, signing, and document protection.
- Dedicated vertical tablet layout for Create PDF.
- Validation of Office conversion across representative files.
- Public APK or stable release.

The 15% estimate reflects implemented foundations and tools across a wider planned product. It does not mean every listed feature has completed device or release validation.

## Vision

Dockly aims to provide an offline-first Android workspace for viewing Office, PDF, OpenDocument, TXT, and CSV files; managing authorized document locations; organizing recent files and favorites; and working with PDF tools without mandatory accounts, advertising, tracking, or remote document uploads.

## Technology

- Kotlin and Jetpack Compose.
- Gradle Kotlin DSL and Version Catalog.
- Android Storage Access Framework.
- Android `PdfRenderer` for the initial PDF implementation.
- DataStore for local preferences.
- Coroutines for work outside the main thread.

## Development requirements

- JDK 17.
- Android SDK Platform 36 and Android Build Tools.
- Android device or emulator with API 26 or newer.

Run the checks from the project root:

```bash
./gradlew test
./gradlew assembleDebug
```

These commands create a local development APK for testing. No APK is currently published as a release artifact.

## Privacy and security

- Documents are processed locally.
- Document selection uses the Storage Access Framework. The PDF export browser requests shared storage access to browse and save folders in Dockly.
- No advertising, tracking, or mandatory accounts.
- No credentials or API keys belong in the repository.
- Active document content and macros are not executed.
- Original documents are not modified while they are being viewed.

## License

Dockly is distributed under the [Mozilla Public License 2.0](LICENSE).

## Other languages

- [Español](README.es.md)
- [Français](README.fr.md)
