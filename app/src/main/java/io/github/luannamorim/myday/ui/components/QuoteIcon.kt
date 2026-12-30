package io.github.luannamorim.myday.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** Opening quotation marks, for the phrase on Today. */
val QuoteIcon: ImageVector by lazy {
    ImageVector.Builder(name = "Quote", defaultWidth = 18.dp, defaultHeight = 14.dp, viewportWidth = 28f, viewportHeight = 22f)
        .addPath(PathParser().parsePathString(QUOTE_PATH).toNodes(), fill = SolidColor(Color.Black))
        .build()
}

private const val QUOTE_PATH =
    "M11.2,0C4.6,2.2 0,7.7 0,14.6 0,19 2.5,22 6.2,22c3.3,0 5.7,-2.4 5.7,-5.6 0,-3.1 -2.2,-5.3 -5.2,-5.3 -0.6,0 -1.1,0.1 -1.5,0.2 0.6,-3.3 3.4,-6.5 7.1,-8.2z" +
        "M26.9,0C20.3,2.2 15.7,7.7 15.7,14.6c0,4.4 2.5,7.4 6.2,7.4 3.3,0 5.7,-2.4 5.7,-5.6 0,-3.1 -2.2,-5.3 -5.2,-5.3 -0.6,0 -1.1,0.1 -1.5,0.2 0.6,-3.3 3.4,-6.5 7.1,-8.2z"
