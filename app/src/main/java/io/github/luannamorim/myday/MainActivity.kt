package io.github.luannamorim.myday

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.luannamorim.myday.domain.model.ThemeMode
import io.github.luannamorim.myday.ui.navigation.AppViewModel
import io.github.luannamorim.myday.ui.navigation.MyDayNavHost
import io.github.luannamorim.myday.ui.theme.MyDayTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val app: AppViewModel by viewModels()

    /** Incremented whenever an intent asks for today (a reminder) or for the backup screen. */
    private val openTodayRequest = mutableIntStateOf(0)
    private val openBackupRequest = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        // Hold the splash until the theme is known, so the light theme doesn't start with a dark flash.
        installSplashScreen().setKeepOnScreenCondition { app.settings.value == null }
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handle(intent)
        setContent {
            val settings by app.settings.collectAsStateWithLifecycle()
            val mode = settings?.themeMode ?: ThemeMode.DARK
            val dark = when (mode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            DisposableEffect(dark) {
                val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose { }
            }
            MyDayTheme(mode) {
                MyDayNavHost(
                    openTodayRequest = openTodayRequest.intValue,
                    openBackupRequest = openBackupRequest.intValue,
                    appViewModel = app,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent?) {
        when (intent?.action) {
            ACTION_OPEN_TODAY -> openTodayRequest.intValue++
            ACTION_OPEN_BACKUP -> openBackupRequest.intValue++
        }
    }

    companion object {
        /** A reminder was tapped. */
        const val ACTION_OPEN_TODAY = "io.github.luannamorim.myday.action.OPEN_TODAY"
        const val ACTION_OPEN_BACKUP = "io.github.luannamorim.myday.action.OPEN_BACKUP"
    }
}
