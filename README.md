# Dockly

**All your documents. One app.**

Dockly is a native Android document viewer and PDF toolkit focused on private, offline work. The project is built with Kotlin and Jetpack Compose and aims to bring document viewing, file management, favorites, and PDF tools together in one application.

> **Development status:** Dockly is actively being built and is currently around **2% of the planned project vision**. There is no public APK yet because the application is still in development and no stable release has been published.

## Current progress

- Native Android foundation with Kotlin and Jetpack Compose.
- Dockly visual system with Light, Dark, and Liquid Glass themes in progress.
- Custom navigation dock and reusable Compose components.
- Initial Home, Files, Favorites, PDF Tools, and Settings screens.
- Local file selection through Android Storage Access Framework.
- Initial PDF viewing through Android `PdfRenderer`.
- Base contracts for future document engines.

## Not available yet

- Office document rendering for DOC, DOCX, XLS, XLSX, PPT, and PPTX.
- Persistent recent documents and favorites.
- Advanced PDF creation, editing, conversion, and compression.
- Scanning, signing, and document protection.
- Public APK or stable release.

Features that are not listed as available must not be interpreted as completed functionality.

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
- Storage Access Framework is used instead of broad storage permissions.
- No advertising, tracking, or mandatory accounts.
- No credentials or API keys belong in the repository.
- Active document content and macros are not executed.
- Original documents are not modified while they are being viewed.

## License

Dockly is distributed under the [Mozilla Public License 2.0](LICENSE).

## Other languages

- [Español](README.es.md)
- [Français](README.fr.md)
