package io.github.luannamorim.myday.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import io.github.luannamorim.myday.R
import io.github.luannamorim.myday.ui.theme.MyDayShapes
import io.github.luannamorim.myday.ui.theme.MyDayTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyDayTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val c = MyDayTheme.colors
    TopAppBar(
        title = { Text(title, style = MyDayTheme.type.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = modifier,
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.a11y_back))
                }
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = c.background,
            scrolledContainerColor = c.surface,
            titleContentColor = c.textPrimary,
            navigationIconContentColor = c.textPrimary,
            actionIconContentColor = c.textPrimary,
        ),
    )
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
    dismissText: String = stringResource(R.string.action_cancel),
) {
    val c = MyDayTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MyDayShapes.large,
        containerColor = c.surfaceRaised,
        title = { Text(title, style = MyDayTheme.type.title, color = c.textPrimary) },
        text = { Text(message, style = MyDayTheme.type.body, color = c.textSecondary) },
        confirmButton = {
            TextAction(confirmText, onClick = onConfirm, color = if (destructive) c.danger else c.accent)
        },
        dismissButton = { TextAction(dismissText, onClick = onDismiss, color = c.textSecondary) },
    )
}
