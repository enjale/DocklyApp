# Dockly UI specifications

This document records the intended visual behavior and current interaction scope. The latest PDF editor and Liquid Glass changes still need device review. Reference compliance in this document does not imply that every screen has been visually verified.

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

Create PDF follows the supplied three-screen reference. Its start screen offers a blank document and four editable templates. The editor keeps the page, selection handles and page navigation visible above context-sensitive text and image controls. Title actions provide undo, redo and preview through the document menu. The image panel provides replace, crop, rotate and remove actions, followed by size, aspect lock, alignment, order, opacity and background.

## Settings

Group Appearance, Notifications, Storage, Document viewer, Language, Privacy and About in one white card. Display the saved appearance label and open the existing theme picker from Appearance. The other categories are visual rows and do not yet provide settings behavior. Follow the reference image subtitle and use distinct outline icons to make the categories easier to scan. Additional settings and appearance customization are future work.

## Motion and accessibility

The December 13 phone review overrides the original Light gradient and control widths. Use the opaque surfaces and dimensions in DESIGN_SYSTEM.md. Tab hit areas remain stationary. The 56dp capsule glides with cubic Bézier (0.32, 0.06, 0.32, 1), taking 460ms for one tab and up to 586ms for four. Horizontal stretch follows velocity up to 18%, with at most 4.5% vertical compression. A new tap retargets the current position. Icons and labels change tint over 350ms. Press feedback scales the tab contents to 93% over 130ms without a second gray ripple. Compose uses the system animation duration scale. Other controls retain their pressed-state motion. Respect content descriptions, 48dp touch targets, contrast, font scaling, and one language per screen.

## Dark and Liquid Glass

Apply both appearances across all five existing tabs. Dark follows the Light spacing, typography and component hierarchy with solid dark surfaces. Liquid Glass uses the same layout with a shared blue and violet backdrop, refractive floating controls and tinted cards. The effect tiers are documented in DESIGN_SYSTEM.md.

In Liquid Glass, the PDF creation and preview screens expose the shared Dockly wallpaper. The editor tool rail uses the dock's chrome and one moving selection lens. The text and image inspectors and the editor sheets use translucent gradients with polished rims. Repeated controls use tint and borders. PDF paper still displays its document colors.

Selecting Liquid Glass from another appearance shows a confirmation that explains the potential impact on animation smoothness and battery. Enable saves the appearance. Cancel, Back and dismissal return to the appearance picker. The Liquid Glass dock follows taps and horizontal drags with a clear refractive capsule. Light and Dark use the existing dock motion and selection.
