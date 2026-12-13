# Roadmap

## 0.1.0-alpha foundation

- [x] Native Kotlin and Jetpack Compose application shell.
- [x] Light, Dark, and Liquid Glass appearance modes with a shared navigation dock.
- [x] Local file access through Android Storage Access Framework.
- [x] PDF viewing with Android `PdfRenderer`.
- [x] PDF creation with editable text, images, shapes, links, pages, and templates.
- [x] Save created PDFs through the system document picker and preview them in the app.
- [x] Convert DOCX, XLSX, and PPTX to PDF locally through LibreOfficeKit.
- [x] Keep PDF and Office processing behind document engine interfaces.
- [x] English and Spanish user-facing string resources.

## Current work

- [ ] Verify the latest PDF editor, previews, and Liquid Glass surfaces on supported devices.
- [ ] Check PDF export fidelity with mixed text, images, links, and multiple pages.
- [ ] Check Office conversion with representative DOCX, XLSX, and PPTX files, including unsupported or complex documents.
- [ ] Measure Liquid Glass frame pacing and check the API 26 tint fallback and API 31–32 blur path.
- [ ] Improve error recovery for interrupted conversion and save operations.

## Future

- [ ] Replace sample Home, Files, and Favorites content with real local document data.
- [ ] Add document search, persistent recents, and persistent favorites.
- [ ] Add PDF merge, split, compression, scan, signing, and protection workflows.
- [ ] Evaluate viewing support for legacy Office formats and OpenDocument files.
- [ ] Validate large font scaling, RTL layout, and low-memory behavior.
- [ ] Prepare a public release after functional, visual, and compatibility checks.
