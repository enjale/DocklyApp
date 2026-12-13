# Architecture

The first phase intentionally uses one Android application module while boundaries are established in packages. The planned modules will be introduced only when they contain real code.

- `ui`: Compose navigation shell and app-level screens.
- `ui/design`: shared design tokens, theme, reusable surfaces, and dock components.
- `ui/pdf`: PDF tools, creation editor, templates, export preview, and PDF viewing UI.
- `viewer`: lifecycle-aware PDF presentation state.
- `domain`: future platform-independent document contracts.
- `data`: future recent/favorite metadata and persistence.
- `engine`: implementations of document rendering contracts.

The UI selects a `content://` URI through Storage Access Framework. Rendering runs on `Dispatchers.IO`; the current PDF adapter opens pages one at a time, creates bounded bitmaps, and closes renderer resources. Office engines must implement an independent contract and never leak engine types into Compose.
