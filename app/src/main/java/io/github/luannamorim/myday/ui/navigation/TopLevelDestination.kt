package io.github.luannamorim.myday.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.luannamorim.myday.R
import io.github.luannamorim.myday.ui.components.DayLineIcon
import kotlin.reflect.KClass

enum class TopLevelDestination(
    val route: Any,
    val routeClass: KClass<*>,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    TODAY(TodayRoute, TodayRoute::class, R.string.nav_today, DayLineIcon),
    ACTIVITIES(ActivitiesRoute, ActivitiesRoute::class, R.string.nav_activities, Icons.Rounded.Menu),
}
