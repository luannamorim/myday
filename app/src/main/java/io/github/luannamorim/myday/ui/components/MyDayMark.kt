package io.github.luannamorim.myday.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.luannamorim.myday.ui.theme.Geist
import io.github.luannamorim.myday.ui.theme.MyDayTheme
import kotlin.math.cos
import kotlin.math.sin

/**
 * Geometry of the MyDay mark on a 24x24 grid: a rising sun over the horizon. One of its rays is the green
 * dot, "now", as on the day's line. Shared with the launcher/notification vectors (see docs/BRAND.md).
 */
internal object MarkGeometry {
    val center = Offset(12f, 16.4f)
    const val DISC_RADIUS = 4.9f
    const val RAY_START = 8.1f
    const val RAY_END = 9.6f

    /** Degrees, clockwise from 3 o'clock. */
    val rays = listOf(198f, 234f, 270f, 342f)
    const val DOT_ANGLE = 306f
    const val DOT_DISTANCE = 8.95f
    const val DOT_RADIUS = 2.3f
    const val HORIZON_Y = 19.9f
    const val HORIZON_START = 4f
    const val HORIZON_END = 20f
    const val STROKE = 2.6f

    /** Moves the ink (5.5..21.2) to the middle of the grid. */
    const val OFFSET_Y = -1.35f

    fun at(degrees: Float, distance: Float): Offset {
        val rad = Math.toRadians(degrees.toDouble())
        return Offset(center.x + distance * cos(rad).toFloat(), center.y + distance * sin(rad).toFloat())
    }
}

@Composable
fun MyDayMark(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    lineColor: Color = MyDayTheme.colors.textPrimary,
    dotColor: Color = MyDayTheme.colors.accent,
) {
    Canvas(modifier.size(size).semantics { contentDescription = "MyDay" }) {
        val s = this.size.minDimension / 24f
        val g = MarkGeometry
        translate(top = g.OFFSET_Y * s) {
            val r = g.DISC_RADIUS * s
            drawArc(lineColor, startAngle = 180f, sweepAngle = 180f, useCenter = true, topLeft = g.center * s - Offset(r, r), size = Size(r * 2, r * 2))
            fun line(from: Offset, to: Offset) = drawLine(lineColor, from * s, to * s, strokeWidth = g.STROKE * s, cap = StrokeCap.Round)
            line(Offset(g.HORIZON_START, g.HORIZON_Y), Offset(g.HORIZON_END, g.HORIZON_Y))
            g.rays.forEach { line(g.at(it, g.RAY_START), g.at(it, g.RAY_END)) }
            drawCircle(dotColor, radius = g.DOT_RADIUS * s, center = g.at(g.DOT_ANGLE, g.DOT_DISTANCE) * s)
        }
    }
}

@Composable
fun MyDayWordmark(modifier: Modifier = Modifier, fontSize: TextUnit = 22.sp) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MyDayMark(size = (fontSize.value * 1.25f).dp)
        Text(
            text = "myday",
            fontFamily = Geist,
            fontWeight = FontWeight.SemiBold,
            fontSize = fontSize,
            letterSpacing = (-0.04).em,
            color = MyDayTheme.colors.textPrimary,
        )
    }
}
