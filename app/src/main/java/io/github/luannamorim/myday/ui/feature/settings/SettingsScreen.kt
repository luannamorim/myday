package io.github.luannamorim.myday.ui.feature.settings

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.luannamorim.myday.R
import io.github.luannamorim.myday.domain.model.AppSettings
import io.github.luannamorim.myday.domain.model.ThemeMode
import io.github.luannamorim.myday.ui.common.openNotificationSettings
import io.github.luannamorim.myday.ui.components.ContentMaxWidth
import io.github.luannamorim.myday.ui.components.MyDayCard
import io.github.luannamorim.myday.ui.components.MyDayChip
import io.github.luannamorim.myday.ui.components.SectionHeader
import io.github.luannamorim.myday.ui.components.MyDayTopBar
import io.github.luannamorim.myday.ui.components.TextAction
import io.github.luannamorim.myday.ui.theme.MyDayTheme
import io.github.luannamorim.myday.ui.theme.Spacing

@Composable
fun SettingsScreen(
    onOpenBackup: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshSystem()
        onPauseOrDispose { }
    }
    SettingsContent(
        state = state,
        onUpdate = viewModel::update,
        onOpenBackup = onOpenBackup,
        onOpenNotifications = { openNotificationSettings(context) },
        onAllowBattery = {
            @SuppressLint("BatteryLife")
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, "package:${context.packageName}".toUri())
            runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                .onFailure { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        },
        modifier = modifier,
        onBack = onBack,
    )
}

/** Chips that move to the next line whole when they don't fit (long Portuguese labels on small phones). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipGroup(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) { content() }
}

@Composable
fun SettingsContent(
    state: SettingsUiState,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onOpenBackup: () -> Unit,
    onOpenNotifications: () -> Unit,
    onAllowBattery: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
) {
    val c = MyDayTheme.colors
    val s = state.settings
    Scaffold(
        modifier = modifier,
        containerColor = c.background,
        topBar = { MyDayTopBar(stringResource(R.string.nav_settings), onBack = onBack) },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().padding(horizontal = Spacing.screen).padding(top = Spacing.s, bottom = Spacing.xxl),
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                SectionHeader(stringResource(R.string.settings_appearance))
                MyDayCard(Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.settings_theme), style = MyDayTheme.type.caption, color = c.textSecondary)
                    Spacer(Modifier.height(Spacing.s))
                    ChipGroup {
                        listOf(ThemeMode.DARK to R.string.settings_theme_dark, ThemeMode.LIGHT to R.string.settings_theme_light, ThemeMode.SYSTEM to R.string.settings_theme_system)
                            .forEach { (mode, label) -> MyDayChip(stringResource(label), selected = s.themeMode == mode, onClick = { onUpdate { it.copy(themeMode = mode) } }) }
                    }
                }

                SectionHeader(stringResource(R.string.settings_data), Modifier.padding(top = Spacing.s))
                NavRow(Icons.Rounded.Backup, stringResource(R.string.backup_title), stringResource(R.string.settings_backup_hint), onOpenBackup, error = state.backup.lastError != null)

                SectionHeader(stringResource(R.string.settings_system), Modifier.padding(top = Spacing.s))
                StatusRow(
                    title = stringResource(R.string.settings_notifications),
                    ok = state.system.notificationsEnabled,
                    okText = stringResource(R.string.settings_notifications_on),
                    problemText = stringResource(R.string.activities_notifications_off),
                    actionText = stringResource(R.string.settings_open),
                    onAction = onOpenNotifications,
                )
                StatusRow(
                    title = stringResource(R.string.settings_battery),
                    ok = state.system.batteryUnrestricted,
                    okText = stringResource(R.string.settings_battery_ok),
                    problemText = stringResource(R.string.settings_battery_restricted),
                    actionText = stringResource(R.string.settings_battery_allow),
                    onAction = onAllowBattery,
                )

                SectionHeader(stringResource(R.string.settings_about), Modifier.padding(top = Spacing.s))
                MyDayCard(Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.settings_version, state.versionName), style = MyDayTheme.type.bodyStrong, color = c.textPrimary)
                    Text(stringResource(R.string.settings_developed_by), style = MyDayTheme.type.body, color = c.textSecondary)
                    Text(stringResource(R.string.settings_licenses), style = MyDayTheme.type.caption, color = c.textTertiary)
                }
            }
        }
    }
}

@Composable
private fun NavRow(icon: ImageVector, title: String, hint: String, onClick: () -> Unit, error: Boolean = false) {
    val c = MyDayTheme.colors
    MyDayCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = if (error) c.danger else c.textSecondary)
            Spacer(Modifier.width(Spacing.m))
            Column(Modifier.weight(1f)) {
                Text(title, style = MyDayTheme.type.bodyStrong, color = c.textPrimary)
                Text(hint, style = MyDayTheme.type.caption, color = c.textSecondary)
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = c.textTertiary)
        }
    }
}

@Composable
private fun StatusRow(title: String, ok: Boolean, okText: String, problemText: String, actionText: String, onAction: () -> Unit) {
    val c = MyDayTheme.colors
    MyDayCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MyDayTheme.type.bodyStrong, color = c.textPrimary)
                Text(if (ok) okText else problemText, style = MyDayTheme.type.caption, color = if (ok) c.textSecondary else c.warning)
            }
            if (ok) Icon(Icons.Rounded.Check, contentDescription = null, tint = c.accent) else TextAction(actionText, onClick = onAction)
        }
    }
}
