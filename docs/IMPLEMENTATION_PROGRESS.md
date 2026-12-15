# Implementation progress

Updated on 2026-12-14.

## Implemented

- Native Kotlin and Jetpack Compose application shell with Home, Files, Favorites, PDF Tools, and Settings screens.
- Shared Light, Dark, and Liquid Glass appearances, a compact navigation dock, and a sidebar for wide landscape windows.
- Local document selection through Android Storage Access Framework.
- On-demand PDF viewing through Android `PdfRenderer` with bounded page bitmaps.
- PDF creation with blank and template starts, editable text, images, shapes, links, page management, undo and redo, and two-finger canvas zoom.
- Shared in-app PDF preview with page navigation, zoom, rotation, printing, and sharing. The landscape preview places its tools, page count, and zoom controls in the sidebar.
- PDF export through Dockly’s folder browser with a permission gate, internal and removable storage, safe duplicate names, and folder history.
- Local DOCX, XLSX, and PPTX to PDF conversion through LibreOfficeKit, followed by in-app preview and save.
- Separate interfaces for PDF and Office document engines.
- Unit tests cover PDF draft operations, navigation state, document contracts, dock design values, and PDF tools behavior.

## Verification remaining

- Review the current landscape editor and preview with large text, short windows, and the keyboard. Check the Liquid Glass fallback across Android API levels.
- Verify theme restoration on cold launch and navigation when leaving the PDF editor.
- Check export appearance against the editor preview for text, images, links, and multiple pages.
- Exercise Office conversion with representative files and report unsupported document features clearly.
- Measure Liquid Glass performance on refraction-capable devices and check the API 26 tint fallback and API 31–32 blur path.

## Known gaps

- Home, Files, and Favorites still contain sample document data. Search, real file indexing, recent history, and persistent favorites are not implemented.
- PDF merge, split, compression, scanning, signing, and protection are not implemented.
- General Office document viewing and editing are not implemented. The current Office flow converts DOCX, XLSX, and PPTX to PDF.
- Liquid Glass fallback behavior and the latest PDF editor changes have not been visually verified across API levels on the current build.
- A public APK and stable release are not available.

## Mobile review

The user accepted the mobile PDF creator as complete for its current scope. The phone review confirmed that rapid scrolling in the SD card folder list felt smoother in Light after the second performance pass. The remaining checks above cover other devices, appearances, and document types.

## Test status

All 29 unit tests passed. A debug APK was built and installed locally for the folder browser review.
