package io.github.luannamorim.myday.domain.model

import kotlinx.serialization.Serializable

enum class ThemeMode { DARK, LIGHT, SYSTEM }

@Serializable
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val autoBackup: Boolean = true,
)
