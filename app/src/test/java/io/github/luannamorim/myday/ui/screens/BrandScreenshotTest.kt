package io.github.luannamorim.myday.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.luannamorim.myday.R
import io.github.luannamorim.myday.testutil.PHONE
import io.github.luannamorim.myday.testutil.snapBothThemes
import io.github.luannamorim.myday.ui.components.MyDayMark
import io.github.luannamorim.myday.ui.components.MyDayWordmark
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The README header and every use of the mark: sizes, launcher icon, themed icon and notification icon. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = PHONE)
class BrandScreenshotTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun header() = compose.snapBothThemes("brand_header") {
        Box(Modifier.padding(horizontal = 56.dp, vertical = 40.dp)) { MyDayWordmark(fontSize = 48.sp) }
    }

    @Test
    fun catalog() = compose.snapBothThemes("brand_catalog") {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(28.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                listOf(96, 48, 32, 24, 16).forEach { MyDayMark(size = it.dp) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                listOf(RoundedCornerShape(50), RoundedCornerShape(28)).forEach { shape ->
                    Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(108.dp).clip(shape).background(Color(0xFF0B0B0C)))
                }
                Image(painterResource(R.drawable.ic_launcher_monochrome), null, Modifier.size(108.dp).clip(RoundedCornerShape(50)).background(Color(0xFF3A4A3A)))
            }
            Image(painterResource(R.drawable.ic_stat_myday), null, Modifier.size(24.dp).background(Color(0xFF3A3A40)))
        }
    }
}
