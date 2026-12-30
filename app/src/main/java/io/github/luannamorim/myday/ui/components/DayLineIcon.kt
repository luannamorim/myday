package io.github.luannamorim.myday.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** The day's line in small: a rail with "now" on it and three entries. */
val DayLineIcon: ImageVector = ImageVector.Builder("DayLine", 24.dp, 24.dp, 24f, 24f).apply {
    path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
        moveTo(6f, 4f); verticalLineTo(7.5f)
        moveTo(6f, 16.5f); verticalLineTo(20f)
        moveTo(12.5f, 7f); horizontalLineTo(19f)
        moveTo(12.5f, 12f); horizontalLineTo(19f)
        moveTo(12.5f, 17f); horizontalLineTo(19f)
        moveTo(4f, 12f)
        arcToRelative(2f, 2f, 0f, true, true, 4f, 0f)
        arcToRelative(2f, 2f, 0f, true, true, -4f, 0f)
    }
}.build()
