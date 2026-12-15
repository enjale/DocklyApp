# Dockly UI specifications

This document records the intended visual behavior and current interaction scope. The user has verified the PDF creator on a mobile device. The separate vertical layout for tablets remains future work.

## HTML mapping

The supplied HTML defines a 390px reference viewport, 17px screen inset, 34px brand, 49px search field, four-column quick actions, 67px file rows, a 56px FAB at `bottom:109px`, and a 72px dock at `bottom:23px`. Compose uses dp equivalents and preserves the same relationships.

## Home

Order: brand/profile header, search, Word/Excel/PowerPoint/PDF quick actions, `Recent files`, then document rows. Each row has a format icon, ellipsized filename, size/date metadata, and an options button. No greeting, account card, banner, statistics, or promotional content.

## Files

Follow the HTML order of brand, Files title, search, All/Word/Excel/PowerPoint/PDF pills, name sort and view icons, three sample folders, then four sample files. Keep the existing system picker available from the same wide add button as Home. Reserve a separate space for the button below the scroll viewport. Search, filters, sorting, folder access and sample file actions are visual at this checkpoint. Real files must use SAF.

## Favorites

Follow the HTML brand, title, subtitle, format pills and three starred sample documents. Use the same document icons and card text hierarchy as Home. Real persisted references, removal, filtering and the empty state are future work.

## PDF Tools

Use the eight tools in the HTML, from Create PDF to Scan document, in two equal columns. Each card has an outline icon and a short label. Create PDF opens an A4 page editor with styled text blocks and movable and resizable JPEG and PNG images. Convert PDF opens the local DOCX, XLSX, and PPTX picker for LibreOfficeKit export. Both flows show progress, render the generated PDF in an in-app preview, and let the user choose where to save it. Only Create PDF and Convert PDF are currently functional. The other six cards remain disabled.

Create PDF follows the supplied three-screen reference. Its start screen offers a blank document and four editable templates. The editor keeps the page, selection handles and page navigation visible above context-sensitive controls. The title bar offers undo, redo, and a floppy disk icon that opens PDF preview directly. Saving remains an action in the preview. Edit and remove text or links from the text inspector, remove shapes and images from their inspectors, and remove pages from the Pages sheet. The image panel provides replace, crop, rotate and remove actions, followed by size, aspect lock, alignment, order, opacity and background. The user confirmed the PDF creator works as intended on mobile, including its controls and preview.

The Pages sheet expands an inline Portrait and Landscape selector for the whole A4 document. New documents start in portrait, and added or duplicated pages retain the document orientation. Choosing either option applies it to every page, including when a draft starts with mixed orientations. Text reflows and image and shape frames fit without stretching. The editor, thumbnails, and export use the updated page dimensions. One Undo restores the entire previous layout. The user confirmed the orientation controls work on mobile.

Pinch the editor canvas with two fingers to zoom from fitted size to 4×. Move both fingers to pan the enlarged page. The workspace clips the page at its edges and keeps the controls outside the zoom. The page and its contents scale uniformly in portrait and landscape. One-finger taps and drags still edit objects, and zoom stays out of the undo history and export. Changing pages or paper orientation starts at fitted size. Device verification of the gesture is pending in both window orientations, including pinches over content and while the keyboard is open.

Delete removes the current page immediately and keeps at least one page in the draft. The Pages sheet uses larger thumbnails with a 68 dp short edge. Tap a thumbnail to open its page, or hold it and drag to reorder directly. The strip scrolls near either edge during a drag, and releasing a page commits one undo step. Canceling the gesture restores the previous order. Screen readers can move a thumbnail earlier or later through its accessibility actions. The user confirmed the page controls work on mobile. A separate vertical tablet layout remains future work.

### PDF preview

The editor title starts with the localized untitled name. Tap it to edit directly in the header. Done, leaving the field, or opening preview confirms the name. An empty name uses the default, and a typed PDF extension is stripped before the file suggestion adds its extension. Preview information, Save as, share, and print use the renamed file suggestion. The user verified title editing on mobile.

Create and Convert share the same preview. The header groups Back, Save as, and the options menu. The compact layout uses a neutral paper surface with side navigation, a centered page count, and a floating Zoom, Fit, and Rotate dock. Light and Dark use solid surfaces in the same layout. On narrow screens or with larger text, the save action wraps below the title. Liquid Glass uses the shared wallpaper, optical surfaces on the fixed header and dock, and painted glass for the menu and smaller controls.

On wide landscape windows, the header spans the viewport. A full-height leading dock contains Zoom, Fit, and Rotate. Separate dock capsules show the zoom stepper and the page count. Zoom is selected initially and toggles the stepper. The dock scrolls when height or text size limits the available space. The paper uses the full height of the reading area beside the dock, with page arrows at its edges. The Dark palette uses the navy surfaces and blue accents of the supplied landscape reference. Light and Liquid Glass follow the same arrangement with their own surfaces. Device verification is pending for this layout, including proportional spacing, large text, and short landscape windows.

The options menu opens Android sharing and printing for the generated PDF. Save as first checks shared storage access. Android 11 and newer use the system's All files access setting. Earlier versions use the storage permission prompt. Without permission, Dockly displays the access notice and hides the browser. Returning after granting access opens the internal shared storage folders inside Dockly. Other readable mounted volumes are available from the storage locations menu. The user can edit the file name, browse subfolders, and save in a writable folder. Existing files keep their contents, and duplicate names receive a numbered suffix. Android Back and the header arrow restore the previous folder list and its scroll position. Back from the save confirmation also returns to the previous folder list. Back from the initial folder list restores the preview. Device verification is pending for granting, denying, and revoking access, browsing internal and removable storage, and saving and navigating back across Android versions.

Full screen hides the app controls and system bars. The thumbnail picker jumps to a page, and continuous scrolling loads pages as they enter view. Document information shows the suggested filename, page count, and file size. Zoom, Fit, and Rotate affect viewing only. Rendering and file copies run off the main thread, and thumbnail images have their own smaller render size. Share grants read access only to an explicitly selected receiving app through the Android chooser.

The Save as name field uses a filled card with a PDF mark, a persistent label, and a stronger outline while editing. Light and Dark use solid surfaces. Liquid Glass uses the painted sheet material across supported Android versions. The field shows an inline message if the name is invalid. Device verification of the revised field is pending in all three appearances.

Storage locations uses the same rounded popup and appearance surfaces as the preview options menu. A storage icon identifies each row, and a check marks the volume that contains the current folder. Device verification of the popup is pending on a device with multiple mounted volumes.

The folder browser prepares upcoming rows and keeps recently visible rows available when the user reverses direction. Folder text measurement can run in the background. Directory checks run off the main thread and stop when the user changes folders. Dockly checks write access for the current folder and gives repeated rows a painted surface without per-row shadows. The user verified smoother fast scrolling in the SD card folder list in Light on a phone. The other appearances and the standalone PDF viewer remain pending device verification for this pass. The standalone viewer renders pages as they enter its scrolling list, caps bitmap dimensions, and closes the renderer when the viewer closes.

The user confirmed the Create PDF preview and controls work on mobile. Device review remains for converted PDFs and the separate vertical tablet layout.

## Settings

Group Appearance, Notifications, Storage, Document viewer, Language, Privacy and About in one white card. Display the saved appearance label and open the existing theme picker from Appearance. The other categories are visual rows and do not yet provide settings behavior. Follow the reference image subtitle and use distinct outline icons to make the categories easier to scan. Additional settings and appearance customization are future work.

## Landscape windows

Landscape windows at least 590 dp wide use a leading sidebar with the Dockly logo and the same five destinations as the bottom dock. Home shows search and profile together. Files and Favorites retain their lists, PDF Tools displays four cards per row, and Settings uses two groups. Narrower windows use the existing compact layout. Light, Dark, and Liquid Glass share the layout and keep their existing surfaces.

Create PDF places its command rail beside the page and its scrollable inspector on the opposite side. The page keeps its document aspect ratio when the device rotates. Editor forms use the trailing side. The dedicated portrait layout for tablets remains future work.

The supplied landscape reference guides this pass. Device review is pending for short phone windows, landscape tablets, larger text, keyboard use, rotation during editing, and Liquid Glass across its supported tiers.

## Motion and accessibility

The December 13 phone review overrides the original Light gradient and control widths. Use the opaque surfaces and dimensions in DESIGN_SYSTEM.md. Tab hit areas remain stationary. The 56dp capsule glides with cubic Bézier (0.32, 0.06, 0.32, 1), taking 460ms for one tab and up to 586ms for four. Horizontal stretch follows velocity up to 18%, with at most 4.5% vertical compression. A new tap retargets the current position. Icons and labels change tint over 350ms. Press feedback scales the tab contents to 93% over 130ms without a second gray ripple. Compose uses the system animation duration scale. Other controls retain their pressed-state motion. Respect content descriptions, 48dp touch targets, contrast, font scaling, and one language per screen.

## Dark and Liquid Glass

Apply both appearances across all five existing tabs. Dark follows the Light spacing, typography and component hierarchy with solid dark surfaces. Liquid Glass uses the same layout with a shared blue and violet backdrop, refractive floating controls and tinted cards. The effect tiers are documented in DESIGN_SYSTEM.md.

In Liquid Glass, the PDF creation and preview screens expose the shared Dockly wallpaper beneath a contrast tint. The start cards use clear highlights, thin directional rims, and circular icon badges. The editor header and tool rail float above the page, and the rail retains one moving selection lens. The page counter and text and image inspectors use rounded translucent surfaces. Editor sheets float above the workspace and fit their content up to a scrollable height limit. Shape choices use high contrast symbols and a brighter selected surface. PDF paper and template thumbnails display their document colors.

All three appearances use the same floating capsules for the PDF editor header and tool rail. Light uses an opaque white surface with a thin border and shadow. Dark uses an opaque dark surface with a thin border. The rail moves one selected capsule behind the tools in every appearance. Light and Dark use their dock selection colors. The user verified the mobile PDF creator across the intended interface. A dedicated vertical tablet layout remains future work.

The header and rail reuse the existing refraction and blur tiers. On API 26–30 and low memory devices, their gradients and rims provide the fallback. The inspectors, sheets and repeated controls use gradients and rims at every tier. User verification covers the mobile device used for review. Compatibility checks across Android API tiers and device sizes remain engineering follow-up.

Liquid Glass editor sheets follow the Home dock approach. Compose measures the sheet before starting the animation and reads motion from its graphics layer. The moving layer owns the sheet clip and shadow. The document page has its own drawing layer so the sheet can move independently. The entrance, exit, and return after a short drag use the dock easing curve and its 130 ms tap duration. The selected tool uses a painted highlight while a sheet is mounted. Check frame pacing on a phone during the first and subsequent openings of Shape, Link, Pages and text formatting. Include a draft with content and repeat with the keyboard open.

The text inspector shows the applied color in a read-only swatch. Its rainbow button opens the floating color sheet in Light, Dark, and Liquid Glass. In the shape sheet, Fill and Border open the same picker above the current form. The figure, stroke width, and scroll position stay in place when the picker closes. The picker accepts transparent fill and border where the shape supports them. Apply updates the shape draft, and Insert or Apply commits the shape to the PDF. The editor and export renderer use the same RGB values.

The color picker uses a short lift and fade with the dock easing curve and a 150 ms transition in all three appearances. It provides a continuous hue and saturation wheel, a brightness slider, editable and copyable HEX, and seven presets. During a drag, the marker and preview update live. The HEX field and brightness gradient update after release. For text, Apply writes the selected color to the block or sets the style for new text. Inside Edit text, Apply updates the local draft. Cancel preserves the previous color. The user verified the mobile PDF creator and its color controls.

Selecting Liquid Glass from another appearance shows a confirmation that explains the potential impact on animation smoothness and battery. Enable saves the appearance. Cancel, Back and dismissal return to the appearance picker. The Liquid Glass dock follows taps and horizontal drags with a clear refractive capsule. Light and Dark use the existing dock motion and selection.
