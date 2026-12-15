package com.enjale.docly.ui.design

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class AppearanceMode { Light, Dark, LiquidGlass }
enum class GlassQuality { High, Balanced, Low }

enum class DocklyAccent(val value: Color) {
    Blue(Color(0xFF1769FF)), Sky(Color(0xFF0EA5E9)), Purple(Color(0xFF8B5CF6)),
    Green(Color(0xFF22C55E)), Teal(Color(0xFF14B8A6)), Orange(Color(0xFFF97316)),
    Pink(Color(0xFFEC4899)), Red(Color(0xFFEF4444)), Graphite(Color(0xFF64748B))
}

@Immutable
data class GlassConfiguration(
    val quality: GlassQuality = GlassQuality.Balanced,
    val blurRadius: Dp = 12.dp,
    val refraction: Dp = 2.dp,
    val surfaceOpacity: Float = 0.15f,
    val borderOpacity: Float = 0.40f,
    val highlightOpacity: Float = 0.70f,
    val reduceTransparency: Boolean = false
)

@Immutable
data class DocklyColors(
    val background: Color, val backgroundSecondary: Color, val surface: Color, val surfaceSecondary: Color,
    val surfaceVariant: Color, val primary: Color, val primaryPressed: Color, val primaryContainer: Color,
    val textPrimary: Color, val textSecondary: Color, val textDisabled: Color, val border: Color,
    val divider: Color, val iconPrimary: Color, val iconSecondary: Color, val dockBackground: Color,
    val dockSelected: Color, val dockSelectedIcon: Color, val shadow: Color, val gradientStart: Color,
    val gradientMiddle: Color, val gradientEnd: Color, val isGlass: Boolean = false,
    val glassSurface: Color = Color.Transparent, val glassBorder: Color = Color.Transparent
)

object DocklyPalette {
    val light = DocklyColors(
        background = Color(0xFFF4F5F9),
        backgroundSecondary = Color(0xFFFAFAFA),
        surface = Color.White,
        surfaceSecondary = Color(0xFFF7F7F8),
        surfaceVariant = Color(0xFFE9ECF3),
        primary = Color(0xFF1769FF),
        primaryPressed = Color(0xFF0054DB),
        primaryContainer = Color(0xFFEAF2FF),
        textPrimary = Color(0xFF101426),
        textSecondary = Color(0xFF526079),
        textDisabled = Color(0xFF929BAE),
        border = Color(0xFFEBEDF3),
        divider = Color(0xFFE4E6EA),
        iconPrimary = Color(0xFF101426),
        iconSecondary = Color(0xFF526079),
        dockBackground = Color.White,
        dockSelected = Color(0xFFE1EDFF),
        dockSelectedIcon = Color(0xFF075CD6),
        shadow = Color(0xFF182B60),
        gradientStart = Color.White,
        gradientMiddle = Color.White,
        gradientEnd = Color.White
    )
    val dark = DocklyColors(
        background = Color(0xFF0D111A),
        backgroundSecondary = Color(0xFF111722),
        surface = Color(0xFF191F2B),
        surfaceSecondary = Color(0xFF1D2533),
        surfaceVariant = Color(0xFF222B3A),
        primary = Color(0xFF73A8FF),
        primaryPressed = Color(0xFF91BBFF),
        primaryContainer = Color(0xFF1B355D),
        textPrimary = Color(0xFFF5F7FF),
        textSecondary = Color(0xFFB7C1D3),
        textDisabled = Color(0xFF8794AC),
        border = Color(0xFF2B3545),
        divider = Color(0xFF2B3545),
        iconPrimary = Color(0xFFF5F7FF),
        iconSecondary = Color(0xFFB7C1D3),
        dockBackground = Color(0xFF171E29),
        dockSelected = Color(0xFF21416C),
        dockSelectedIcon = Color(0xFFD2E5FF),
        shadow = Color.Black,
        gradientStart = Color(0xFF0D111A),
        gradientMiddle = Color(0xFF0D111A),
        gradientEnd = Color(0xFF0D111A)
    )

    val liquidGlass = DocklyColors(
        background = Color(0xFF193762),
        backgroundSecondary = Color(0xFF172D50),
        surface = Color(0x44234171),
        surfaceSecondary = Color(0xFF233C66),
        surfaceVariant = Color(0x72416C9C),
        primary = Color(0xFFB6DDFF),
        primaryPressed = Color(0xFF98CCFF),
        primaryContainer = Color(0x8566ADFF),
        textPrimary = Color.White,
        textSecondary = Color(0xFFE1EBFF),
        textDisabled = Color(0xFFBECBE5),
        border = Color(0x59E0F1FF),
        divider = Color(0x37D6E7FF),
        iconPrimary = Color.White,
        iconSecondary = Color(0xFFE1EBFF),
        dockBackground = Color(0x75243C66),
        dockSelected = Color(0x93375694),
        dockSelectedIcon = Color.White,
        shadow = Color(0x66102451),
        gradientStart = Color(0xFF2B5C95),
        gradientMiddle = Color(0xFF1C4275),
        gradientEnd = Color(0xFF343673),
        isGlass = true,
        glassSurface = Color(0x52446598),
        glassBorder = Color(0x75E1F2FF)
    )

}

object DocklySpacing { val xs = 4.dp; val sm = 8.dp; val md = 12.dp; val default = 16.dp; val lg = 20.dp; val xl = 24.dp; val section = 32.dp }
object DocklyShapes {
    val fileCard = 18.dp
    val small = 8.dp
    val medium = 12.dp
    val document = 16.dp
    val tool = 20.dp
    val search = 24.dp
    val dialog = 28.dp
    val dock = 36.dp
}
object DocklyDimensions {
    val homeInset = 11.dp
    val homeSearchHeight = 49.dp
    val wideFab = 68.dp
    val fabEndInset = 18.dp
    val fabBottomInset = 109.dp
    val fileCardHeight = 68.dp
    val fileIconWidth = 38.dp
    val fileIconHeight = 42.dp
    val screenPadding = 16.dp
    val cardHeight = 72.dp
    val searchHeight = 52.dp
    val fab = 56.dp
    val dockHeight = 72.dp
    val dockMargin = 9.dp
    val tabBottomInset = 96.dp
    val icon = 24.dp
    val documentIcon = 40.dp
}
object DocklyTypography {
    val homeLogo = 39.sp
    val fileTitle = 15.sp
    val logo = 34.sp
    val screenTitle = 26.sp
    val sectionTitle = 20.sp
    val documentTitle = 16.sp
    val body = 14.sp
    val secondary = 13.sp
    val caption = 12.sp
    val nav = 11.sp
}
internal object DocklyWideLayout {
    val minWidth = 590.dp
    val navigationWidth = 156.dp
    val navigationCorner = 24.dp
    val navigationItemHeight = 44.dp
    val openButtonSize = 48.dp
    val fileRowHeight = 54.dp
    val quickActionHeight = 74.dp
    val pdfToolHeight = 72.dp
    val pdfToolPadding = 12.dp
    val editorToolWidth = 88.dp
    val editorToolHeight = 48.dp
    val editorInspectorMinWidth = 218.dp
    val editorInspectorMaxWidth = 326.dp
    const val editorInspectorWidthFraction = 0.38f
    val editorSheetWidth = 440.dp
    const val sheetHeightFraction = 0.88f
    val templateWidth = 170.dp
}
object DocklyMotion {
    val glide = CubicBezierEasing(0.32f, 0.06f, 0.32f, 1f)
    const val pressedScale = 0.97f
    const val selectionDurationMillis = 220
    const val surfaceDurationMillis = 180
    // Give longer trips more frames without slowing adjacent tab switches.
    fun dockSlideMillis(distance: Float) =
        460 + ((distance - 1f).coerceIn(0f, 3f) * 42f).toInt()
    const val dockTintDurationMillis = 350
    const val dockPressMillis = 130
    const val dockPressScale = 0.93f
    const val dockStretch = 0.18f
    const val editorSheetEnterMillis = 340
    const val editorSheetExitMillis = 240
    const val editorSheetSettleMillis = 210
    const val floatingSheetMillis = 150
    const val editorImeSettleMillis = 80L
}

object DocklyDocumentColors {
    val word = Color(0xFF185ABD); val excel = Color(0xFF107C41); val powerPoint = Color(0xFFD35230)
    val pdf = Color(0xFFE53935); val folder = Color(0xFF4295F5); val image = Color(0xFF9333EA)
    val txt = Color(0xFF64748B); val csv = Color(0xFF0D9488); val openDocument = Color(0xFF7259D9)
}

fun documentColor(type: String, dark: Boolean = false): Color = when (type.lowercase()) {
    "word", "doc", "docx" -> if (dark) Color(0xFF103F91) else Color(0xFF185ABD)
    "excel", "xls", "xlsx" -> if (dark) Color(0xFF07532C) else Color(0xFF107C41)
    "powerpoint", "ppt", "pptx" -> if (dark) Color(0xFFB93619) else Color(0xFFD35230)
    "pdf" -> if (dark) Color(0xFFA91F28) else Color(0xFFE53935)
    "folder" -> if (dark) Color(0xFF2469CE) else Color(0xFF4295F5)
    "image" -> if (dark) Color(0xFF6B21A8) else Color(0xFF9333EA)
    else -> if (dark) Color(0xFF475569) else Color(0xFF64748B)
}

fun documentGradient(type: String, dark: Boolean = false): Color = when (type.lowercase()) {
    "word", "doc", "docx" -> if (dark) Color(0xFF103F91) else Color(0xFF3988F5)
    "excel", "xls", "xlsx" -> if (dark) Color(0xFF07532C) else Color(0xFF35B879)
    "powerpoint", "ppt", "pptx" -> if (dark) Color(0xFFB93619) else Color(0xFFFF985C)
    "pdf" -> if (dark) Color(0xFFA91F28) else Color(0xFFFF6666)
    "folder" -> if (dark) Color(0xFF2469CE) else Color(0xFF83C5FF)
    "image" -> if (dark) Color(0xFF6B21A8) else Color(0xFFC084FC)
    else -> if (dark) Color(0xFF334155) else Color(0xFF94A3B8)
}

internal object LibraryLayout {
    val headerInset = 5.dp
    val headerTop = 15.dp
    val headerGap = 14.dp
    val outlineSize = 23.dp
    val toolbarHeight = 32.dp
    val filesRowHeight = 62.dp
    val filesRowGap = 7.dp
    val filesListBottomInset = DocklyDimensions.fabBottomInset + DocklyDimensions.fab + 4.dp
    val filterHeight = 38.dp
    val filterGap = 7.dp
    val filterSidePadding = 13.dp
    val rowGap = 8.dp
    val toolGap = 12.dp
    val toolHeight = 100.dp
    val toolPadding = 17.dp
    val settingsRowHeight = 55.dp
    val settingsInset = 14.dp
    val trailingWidth = 48.dp
}

internal object PdfEditorLayout {
    val paper = Color.White
    val paperInk = Color.Black
    val selection = DocklyPalette.light.primary
    val workspaceLightTop = Color(0xFFF1F1FD)
    val workspaceLightBottom = Color(0xFFE0E3FA)
    val workspaceCornerLight = Color(0xFFD9DDFC)
    val inspectorLightTop = Color(0xFFFAFAFF)
    val inspectorLightBottom = Color(0xFFF0F1FC)
    val editorTileLight = Color(0xFFE8E9F9)
    val activeTileLight = Color(0xFFDADDFB)
    val controlBorderLight = Color(0xFFD6DAF2)
    val editorSheetScrim = Color(0xFF20245A).copy(alpha = 0.18f)
    val sheetPrimary = Color(0xFF574CE6)
    val sheetPrimaryInk = Color.White
    val sheetBadgeStart = Color(0xFFDED7FF)
    val sheetBadgeEnd = Color(0xFFCCD9FF)
    val sheetAccentInk = Color(0xFF392CCC)
    val sheetHandle = Color(0xFFB5B8D9)
    val sheetHeading = 21.sp
    val sheetBadgeSize = 54.dp
    val sheetShapeHeight = 78.dp
    val sheetThumbnailWidth = 68.dp
    val pageReorderEdge = 36.dp
    val pageReorderScrollSpeed = 480.dp
    val sheetMaxHeight = 700.dp
    val sheetMaxWidth = 600.dp
    val sheetDragDismissDistance = 72.dp
    val sheetDragDismissVelocity = 850.dp
    const val sheetHeightFraction = 0.68f
    const val textSheetHeightFraction = 0.77f
    val sheetHandleWidth = 30.dp
    val sheetHandleHeight = 4.dp
    val sheetSwatch = 26.dp
    val deleteTileLight = Color(0xFFF9EAF0)
    val colorSweep = listOf(
        Color(0xFFE35B71), Color(0xFFF3C667), Color(0xFF61C399),
        Color(0xFF589EF0), Color(0xFF9C74D4), Color(0xFFE35B71)
    )
    val paperShadowLight = Color(0xFF7986CF).copy(alpha = 0.22f)
    val startIconTile = 60.dp
    val toolIcon = 21.dp
    val headerIcon = 22.dp
    val headerTitle = 20.sp
    val minHeaderTitle = 14.sp
    val toolLabel = 12.sp
    val pageCounter = 13.sp
    val headerControl = 48.dp
    val previewBadgeSize = headerControl - DocklySpacing.sm
    val topToolHeight = 58.dp
    val commandRailHeight = 66.dp
    val glassPanelInset = DocklyDimensions.dockMargin
    val glassPanelCorner = DocklyShapes.dialog
    val floatingSheetTravel = 30.dp
    val glassControlCorner = DocklyShapes.tool
    val glassStartIcon = 48.dp
    val panelTileHeight = 60.dp
    val panelMaxHeight = 312.dp
    val panelControlHeight = 36.dp
    val panelOuterCorner = 26.dp
    val panelInnerCorner = 14.dp
    val pageSideInset = 26.dp
    val pageTopInset = 14.dp
    val paperCorner = 4.dp
    val paperElevation = 5.dp
    val navigatorWidth = 220.dp
    val navigatorHeight = 52.dp
    val handle = 10.dp
    val maxPageWidth = 520.dp
    const val maxZoom = 4f
    val selectionBorder = 2.dp
    val resizeTouchTarget = 48.dp
    val resizeKnob = 16.dp
}

internal object GlassStyle {
    val azure = Color(0xD76BBDFD)
    val cyan = Color(0xBF52A6E0)
    val violet = Color(0xD89789E5)
    val indigo = Color(0xBA8171D5)
    val ribbon = Color(0x609ACFFF)
    val lowerRibbon = Color(0x78A9B3FF)
    val rimLight = Color(0xADE1F2FF)
    val rimShade = Color(0x4C9CBEEF)
    val reflection = Color(0x56EDF8FF)
    val reflectedEdge = Color(0x44C7DAFF)
    val clearGlare = Color(0x80F1FAFF)
    val selectionFilm = Color(0x12FFFFFF)
    val selectionFlash = Color(0x55FFFFFF)
    val selectionShade = Color(0x38081021)
    val materialTint = Color(0x1AD8EFFF)
    val surfaceTop = Color(0x365D8FC8)
    val surfaceBottom = Color(0x77243E6A)
    val floatingTint = Color(0x66537CB2)
    val modalBackground = Color(0xFF223D69)
    val pdfWorkspaceVeil = Color(0x58121B37)
    val pdfChromeTint = Color(0x6818213C)
    val pdfPanelTop = Color(0x66374562)
    val pdfPanelBottom = Color(0x831E2542)
    val pdfSheetTop = Color(0xDD394C69)
    val pdfSheetBottom = Color(0xEB272C4A)
    val pdfSheetScrim = Color(0x400B1228)
    val pdfControlHighlight = Color(0x35F3F9FF)
    val pdfControlTint = Color(0x15DBEAFF)
    val pdfControlShade = Color(0x19101B33)
    val pdfControlBorder = Color(0x58E8F3FF)
    val pdfSelectedHighlight = Color(0x63D6EEFF)
    val pdfSelectedTint = Color(0x3C9DD4FF)
    val pdfPrimaryTint = Color(0xDE1D4DDC)
    val pdfRimGlint = Color(0xC0F2FAFF)
    val pdfRimShade = Color(0x35EDF5FF)
    val pdfRimWidth = 0.8.dp
    val pdfShadowRadius = 14.dp
    val pdfSheetShadowElevation = 8.dp
    val pdfShadowOffset = 5.dp
    val pdfShadow = Color(0x48222B49)
    val frostedBlur = 14.dp
    val refractiveBlur = 4.dp
    val selectionLensHeight = 12.dp
    val selectionLensDisplacement = 15.dp
    val chromeBlur = 3.dp
    val chromeLensHeight = 17.dp
    val chromeLensDisplacement = 34.dp
    val lensHeight = 12.dp
    val lensDisplacement = 24.dp
}

internal object PdfColorPickerStyle {
    val wheelSize = 206.dp
    val minWheelSize = 136.dp
    val surroundingControlsHeight = 470.dp
    val wheelRim = 1.5.dp
    val wheelMarker = 9.dp
    val markerStroke = 2.5.dp
    val sliderTrack = 10.dp
    val sliderThumb = 22.dp
    val previewSize = 42.dp
    val swatchSize = 26.dp
    val heightFraction = 0.88f
    val minHeightForInspectorClearance = 700.dp
    val shapeControlsClearance = 166.dp
    val markerRing = Color.White
    val markerOutline = Color.Black.copy(alpha = 0.55f)
    val wheelHue = listOf(Color.Red, Color.Magenta, Color.Blue, Color.Cyan, Color.Green, Color.Yellow, Color.Red)
}

internal object PdfPreviewLayout {
    val headerStackWidth = 360.dp
    val headerTextScaleLimit = 1.2f
    val maxChromeWidth = 680.dp
    val maxPaperWidth = 780.dp
    val paperCorner = DocklyShapes.medium
    val paperElevation = 6.dp
    val menuWidth = 320.dp
    val toolbarHeight = 62.dp
    val toolbarDividerHeight = 28.dp
    val counterHeight = 36.dp
    val thumbnailWidth = 96.dp
    val thumbnailHeight = 136.dp
    const val pageEdge = 1600
    const val scrollPageEdge = 1200
    const val thumbnailEdge = 256
    const val minZoom = 1f
    const val maxZoom = 3f
    const val zoomStep = 0.5f
}

internal object PdfSaveNameStyle {
    val lightOutline = Color(0xFF7587A6)
    val darkOutline = Color(0xFF64758E)
    val glassOutline = Color(0xA6D9EAFF)
    val outlineWidth = 1.dp
    val activeOutlineWidth = 2.dp
    val nameSize = 18.sp
}

internal object PdfLandscapePreviewStyle {
    val darkColors = DocklyPalette.dark.copy(
        background = Color(0xFF0B0E18),
        surface = Color(0xFF131A26),
        border = Color(0xFF293547),
        divider = Color(0xFF293547),
        primary = Color(0xFF649DF7),
        dockSelected = Color(0xFF1B396D),
        dockSelectedIcon = DocklyPalette.dark.textPrimary
    )
    val headerInset = DocklySpacing.sm
    val railCorner = DocklyShapes.search
    val minRailWidth = 168.dp
    val maxRailWidth = 244.dp
    val railFontScaleSpace = 32.dp
    const val railWidthFraction = 0.224f
    val bodyTopInset = DocklySpacing.md
    val bodyBottomInset = DocklySpacing.lg
    val maxPaperEndInset = 56.dp
    const val paperEndInsetFraction = 0.075f
}
