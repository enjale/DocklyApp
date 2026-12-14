package com.enjale.docly.ui.design

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser

// Original 24 × 24 SVG outlines from Dockly-Mobile-Fixed.html.
internal enum class DockSymbol(val path: String) {
    Home("M3 10l9-7 9 7v10h-6v-7H9v7H3z"),
    Files("M3 7V5h7l3 3h8v12H3z"),
    Favorites("M12 3l3 6 7 1-5 5 1 7-6-3-6 3 1-7-5-5 7-1z"),
    Tools(
        "M4 3h5q1 0 1 1v5q0 1-1 1H4q-1 0-1-1V4q0-1 1-1z" +
            "M15 3h5q1 0 1 1v5q0 1-1 1h-5q-1 0-1-1V4q0-1 1-1z" +
            "M4 14h5q1 0 1 1v5q0 1-1 1H4q-1 0-1-1v-5q0-1 1-1z" +
            "M15 14h5q1 0 1 1v5q0 1-1 1h-5q-1 0-1-1v-5q0-1 1-1z"
    ),
    Settings("M9 3h6l1 3 3 1 2 5-2 5-3 1-1 3H9l-1-3-3-1-2-5 2-5 3-1zM9 12a3 3 0 1 0 6 0a3 3 0 1 0-6 0z"),
    Search("M4 10a6 6 0 1 0 12 0a6 6 0 1 0-12 0zM15 15l6 6"),
    Add("M12 4v16M4 12h16"),
    File("M5 3h9l5 5v13H5zM14 3v6h5"),
    Chevron("m9 5 7 7-7 7"),
    Convert("M3 7h17l-4-4m5 14H4l4 4"),
    Merge("M5 3h9q2 0 2 2v9q0 2-2 2H5q-2 0-2-2V5q0-2 2-2zM10 8h9q2 0 2 2v9q0 2-2 2h-9q-2 0-2-2v-9q0-2 2-2z"),
    Split("M9 3H4v18h5m6-18h5v18h-5M12 3v4m0 3v4m0 3v4"),
    Compress("m3 3 6 6m0-5v5H4m17-6-6 6m5 0h-5V4M3 21l6-6m-5 0h5v5m12 1-6-6m0 5v-5h5"),
    Edit("m4 16 12-12 4 4L8 20H4z"),
    Sign("M3 18c8-4 13-15 8-14-5 1-6 17 0 13 4-4 4 4 10-1"),
    Sort("M7 4v16m-3-3 3 3 3-3m4-12h6m-6 5h5m-5 5h3"),
    More("M10.4 5a1.6 1.6 0 1 0 3.2 0 1.6 1.6 0 1 0-3.2 0zM10.4 12a1.6 1.6 0 1 0 3.2 0 1.6 1.6 0 1 0-3.2 0zM10.4 19a1.6 1.6 0 1 0 3.2 0 1.6 1.6 0 1 0-3.2 0z"),
    Bell("M18 8a6 6 0 0 0-12 0c0 6-2 7-3 9h18c-1-2-3-3-3-9M10 20a2 2 0 0 0 4 0"),
    Language("M2 12a10 10 0 1 0 20 0 10 10 0 1 0-20 0zm0 0h20M12 2c-6 5-6 15 0 20m0-20c6 5 6 15 0 20"),
    Privacy("M12 3 4 6v5c0 5 3 8 8 10 5-2 8-5 8-10V6zM9 12l2 2 4-4"),
    Info("M2.5 12a9.5 9.5 0 1 0 19 0 9.5 9.5 0 1 0-19 0zM12 11v5m0-8h.01"),
    Sun("M8 12a4 4 0 1 0 8 0 4 4 0 1 0-8 0zM12 2v2m0 16v2M2 12h2m16 0h2M5 5l1.5 1.5m11 11L19 19m0-14-1.5 1.5m-11 11L5 19"),
    Moon("M20.5 15A9 9 0 0 1 9 3.5 9 9 0 1 0 20.5 15z"),
    Layers("m12 3 9 5-9 5-9-5 9-5zm-9 9 9 5 9-5m-18 4 9 5 9-5"),
    Check("m5 12 5 5L19 8"),
    EditorBack("M20 12H4m7-7-7 7 7 7"),
    EditorUndo("M9 4 4 9l5 5M4 9h11a5 5 0 0 1 0 10H9"),
    EditorRedo("m15 4 5 5-5 5m5-5H9a5 5 0 0 0 0 10h6"),
    EditorPreview("M5 3h11l5 5v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2zM7 3v6h8V3M7 21v-7h10v7"),
    EditorText("M4.5 5h15M12 5v14m-3 0h6"),
    EditorImage("M5 3.5h14a1.5 1.5 0 0 1 1.5 1.5v14a1.5 1.5 0 0 1-1.5 1.5H5A1.5 1.5 0 0 1 3.5 19V5A1.5 1.5 0 0 1 5 3.5zM3.5 15.5l5-5 4.5 4.5 3-3 4.5 4.5M14.5 8a1.2 1.2 0 1 0 2.4 0 1.2 1.2 0 0 0-2.4 0z"),
    EditorShape("M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z"),
    EditorLink("M10 13.5l4-4m-6 2-3 3a3.5 3.5 0 0 0 5 5l3-3m-2-9 3-3a3.5 3.5 0 1 1 5 5l-3 3"),
    EditorPage("M6 3.5h12a2.5 2.5 0 0 1 2.5 2.5v12a2.5 2.5 0 0 1-2.5 2.5H6a2.5 2.5 0 0 1-2.5-2.5V6A2.5 2.5 0 0 1 6 3.5zM12 8v8M8 12h8")
}

@Composable
internal fun DockOutline(symbol: DockSymbol, modifier: Modifier, filled: Boolean = false, tint: () -> Color) {
    val path = remember(symbol) { PathParser().parsePathString(symbol.path).toPath() }
    val stroke = remember { Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round) }
    Canvas(modifier) {
        scale(size.minDimension / 24f, pivot = Offset.Zero) {
            drawPath(path, tint(), style = if (filled) Fill else stroke)
        }
    }
}
