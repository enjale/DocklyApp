# Dockly contribution rules

## Scope

Dockly is a native Kotlin Android application for offline document viewing. Keep the source, identifiers, comments, and technical documentation in English. User-facing strings may be localized to English and Spanish.

## Engineering rules

- Keep document engines behind interfaces; UI must not depend on a concrete Office engine.
- Use the Storage Access Framework for document imports. The in-app PDF export browser requests shared storage access only when opened for saving.
- Never upload, modify, or execute active content from user documents.
- Do not add a dependency without checking maintenance, Android compatibility, and license.
- Keep expensive I/O and rendering off the main thread and release native/bitmap resources.
- Do not add placeholder actions that claim to perform unavailable functionality.
- Run unit tests and `./gradlew test` before submitting changes when the Android SDK is available.
- Keep visual values in `ui/design`; do not hardcode screen colors or duplicate screens for appearance modes.
- Liquid Glass effects must have an API 26 fallback and must be benchmarked before adding per-item shaders.
- Treat the Dockly HTML prototype as the official visual reference. Consult the local UI specifications when available.
- Work in phases. A screen is not complete because it compiles: record visual verification status and remaining differences.
- Keep UI files separated by responsibility; do not move the complete interface into `MainActivity.kt`.
- Do not call a visual mock, sample document, or disabled action a real feature.

## Git

Do not commit, push, or make destructive changes unless explicitly requested.
