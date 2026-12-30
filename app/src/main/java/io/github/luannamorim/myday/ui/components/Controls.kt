package io.github.luannamorim.myday.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import io.github.luannamorim.myday.ui.theme.MyDayShapes
import io.github.luannamorim.myday.ui.theme.MyDayTheme

@Composable
fun MyDayChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
) {
    val c = MyDayTheme.colors
    Surface(
        onClick = onClick,
        modifier = modifier.semantics { this.selected = selected },
        shape = MyDayShapes.pill,
        color = if (selected) c.textPrimary else c.surface,
        contentColor = if (selected) c.background else c.textSecondary,
        border = BorderStroke(1.dp, if (selected) c.textPrimary else c.outline),
    ) {
        if (leading == null) {
            Text(text, style = MyDayTheme.type.label, modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp))
        } else {
            Row(Modifier.padding(start = 12.dp, end = 14.dp, top = 9.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                leading()
                Text(text, style = MyDayTheme.type.label, modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}
