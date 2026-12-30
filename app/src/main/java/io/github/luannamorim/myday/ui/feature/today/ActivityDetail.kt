package io.github.luannamorim.myday.ui.feature.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import io.github.luannamorim.myday.R
import io.github.luannamorim.myday.domain.model.DayActivity
import io.github.luannamorim.myday.ui.common.localImageModel
import io.github.luannamorim.myday.ui.theme.MyDayShapes
import io.github.luannamorim.myday.ui.theme.MyDayTheme
import io.github.luannamorim.myday.ui.theme.Spacing

/** The activity over the line, only to look at: photo, name, the whole description and the link. */
@Composable
internal fun ActivityDetailDialog(activity: DayActivity, onOpenLink: (String) -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        // As wide as the screen, so a tap anywhere outside the card closes it.
        Box(
            Modifier.fillMaxSize().pointerInput(onDismiss) { detectTapGestures { onDismiss() } }.padding(horizontal = Spacing.screen, vertical = Spacing.xl),
            contentAlignment = Alignment.Center,
        ) {
            ActivityDetailCard(activity, onOpenLink, onDismiss, Modifier.pointerInput(Unit) { detectTapGestures { } })
        }
    }
}

@Composable
internal fun ActivityDetailCard(activity: DayActivity, onOpenLink: (String) -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val c = MyDayTheme.colors
    val hasPhoto = activity.imagePath != null
    Surface(
        modifier.widthIn(max = 440.dp).fillMaxWidth().testTag("detail"),
        shape = MyDayShapes.large,
        color = c.surfaceRaised,
        border = BorderStroke(1.dp, c.outlineStrong),
    ) {
        Box {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                if (hasPhoto) {
                    AsyncImage(
                        model = localImageModel(activity.imagePath),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(262.dp),
                    )
                }
                Column(Modifier.padding(horizontal = 22.dp).padding(top = 20.dp, bottom = if (activity.link == null) 22.dp else 10.dp)) {
                    Text(
                        activity.name,
                        style = MyDayTheme.type.headline,
                        color = c.textPrimary,
                        modifier = Modifier.padding(end = if (hasPhoto) 0.dp else 40.dp).semantics { heading() },
                    )
                    if (activity.description != null) {
                        Text(activity.description, style = MyDayTheme.type.body, color = c.textSecondary, modifier = Modifier.padding(top = Spacing.s))
                    }
                    if (activity.link != null) {
                        LinkRow(activity.link, Modifier.padding(top = Spacing.xs).clickable(role = Role.Button) { onOpenLink(activity.link) }.heightIn(min = 48.dp))
                    }
                }
            }
            IconButton(onClick = onClose, modifier = Modifier.align(Alignment.TopEnd).padding(Spacing.s)) {
                Box(Modifier.size(38.dp).background(if (hasPhoto) c.background.copy(alpha = 0.8f) else c.surfaceRaised, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.a11y_close), tint = if (hasPhoto) c.textPrimary else c.textSecondary, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
