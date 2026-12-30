package io.github.luannamorim.myday.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.luannamorim.myday.domain.day.DaySchedule
import io.github.luannamorim.myday.domain.model.DayActivity
import io.github.luannamorim.myday.testutil.PHONE
import io.github.luannamorim.myday.testutil.PHONE_TALL
import io.github.luannamorim.myday.testutil.SampleDay
import io.github.luannamorim.myday.testutil.snapBothThemes
import io.github.luannamorim.myday.ui.feature.activities.ActivitiesContent
import io.github.luannamorim.myday.ui.feature.activities.ActivitiesUiState
import io.github.luannamorim.myday.ui.feature.editor.ActivityEditorContent
import io.github.luannamorim.myday.ui.feature.editor.ActivityForm
import io.github.luannamorim.myday.ui.feature.editor.EditorUiState
import io.github.luannamorim.myday.ui.feature.settings.SettingsContent
import io.github.luannamorim.myday.ui.feature.settings.SettingsUiState
import io.github.luannamorim.myday.ui.feature.settings.SystemStatus
import io.github.luannamorim.myday.ui.feature.today.TodayContent
import io.github.luannamorim.myday.ui.feature.today.TodayUiState
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.DayOfWeek
import java.time.LocalTime

/** Every screen in both themes; the images land in app/build/outputs/roborazzi with recordRoborazziDebug. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "pt-rBR-$PHONE")
class ScreenshotsTest {
    @get:Rule val compose = createComposeRule()

    @Before fun setUp() = SampleDay.loadPhotosSynchronously()

    private fun line(sample: SampleDay, time: String, activities: List<DayActivity> = sample.activities): TodayUiState {
        val now = sample.today.atTime(LocalTime.parse(time))
        return TodayUiState(sample.today, List(7) { DaySchedule.dayLine(activities, sample.today.plusDays(it.toLong()), now) })
    }

    @Composable
    private fun Today(state: TodayUiState, page: Int = 0) = TodayContent(
        state, onAdd = {}, onOpen = {}, onOpenLink = {},
        pagerState = androidx.compose.foundation.pager.rememberPagerState(initialPage = page) { 7 },
    )

    @Composable
    private fun Editor(state: EditorUiState, is24Hour: Boolean = true) =
        ActivityEditorContent(state, onEdit = {}, onChoosePhoto = {}, onRemovePhoto = {}, onSave = {}, onDelete = {}, onClose = {}, is24Hour = is24Hour)

    @Test fun today_morning() = line(SampleDay(true), "06:45").let { s -> compose.snapBothThemes("today_morning") { Today(s) } }

    @Test fun today_working() = line(SampleDay(true), "10:40").let { s -> compose.snapBothThemes("today_working") { Today(s) } }

    /** The whole day at once, with now inside the work block. */
    @Test
    @Config(qualifiers = "pt-rBR-$PHONE_TALL")
    fun today_whole() = line(SampleDay(true), "13:00").let { s -> compose.snapBothThemes("today_whole") { Today(s) } }

    @Test
    @Config(qualifiers = "pt-rBR-$PHONE_TALL")
    fun today_night() = line(SampleDay(true), "23:10").let { s -> compose.snapBothThemes("today_night") { Today(s) } }

    @Test fun today_evening() = line(SampleDay(true), "17:45").let { s -> compose.snapBothThemes("today_evening") { Today(s) } }

    @Test fun next_day() = line(SampleDay(true), "06:45").let { s -> compose.snapBothThemes("next_day") { Today(s, page = 1) } }

    @Test fun today_empty() = line(SampleDay(true), "06:45", emptyList()).let { s -> compose.snapBothThemes("today_empty") { Today(s) } }

    /** 12-hour clock, English, everything visible at once. */
    @Test
    @Config(qualifiers = PHONE_TALL)
    fun today_english() = line(SampleDay(false), "06:45").let { s -> compose.snapBothThemes("today_english") { Today(s) } }

    /** Narrow phone with the largest font: nothing may be cut or overlap. */
    @Test
    @Config(qualifiers = "pt-rBR-w320dp-h1200dp-xhdpi")
    fun today_largeFont() = line(SampleDay(true), "06:45").let { s ->
        compose.snapBothThemes("today_large_font") {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.6f)) { Today(s) }
        }
    }

    /** English, for the README. */
    @Test
    @Config(qualifiers = "+en-rUS")
    fun readme_today() = line(SampleDay(false), "10:40").let { s -> compose.snapBothThemes("readme_today") { Today(s) } }

    @Test
    @Config(qualifiers = "+en-rUS")
    fun readme_nextDay() = line(SampleDay(false), "06:45").let { s -> compose.snapBothThemes("readme_next_day") { Today(s, page = 1) } }

    @Test
    @Config(qualifiers = "+en-rUS")
    fun readme_activities() = SampleDay(false).let { sample ->
        compose.snapBothThemes("readme_activities") { ActivitiesContent(ActivitiesUiState(sample.today, sample.activities.sortedWith(DaySchedule.ORDER)), {}, {}, {}, {}) }
    }

    @Test
    @Config(qualifiers = "+en-rUS")
    fun readme_editor() = SampleDay(false).let { sample ->
        val form = ActivityForm(
            name = "Workout", minuteOfDay = 420, endMinute = 490, days = setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY), dateEpochDay = sample.today.toEpochDay(),
            description = "Chest and triceps", imagePath = sample.activities[1].imagePath,
        )
        compose.snapBothThemes("readme_editor") { Editor(EditorUiState(form, isNew = false, today = sample.today), is24Hour = false) }
    }

    @Test
    fun activities() = SampleDay(true).let { sample ->
        val gone = DayActivity(9, "Vistoria", 600, date = sample.today.minusDays(3))
        val state = ActivitiesUiState(sample.today, sample.activities.sortedWith(DaySchedule.ORDER) + gone, notificationsEnabled = false)
        compose.snapBothThemes("activities") { ActivitiesContent(state, {}, {}, {}, {}, is24Hour = true) }
    }

    @Test
    fun activities_empty() = compose.snapBothThemes("activities_empty") {
        ActivitiesContent(ActivitiesUiState(SampleDay(true).today, emptyList()), {}, {}, {}, {}, is24Hour = true)
    }

    @Test
    fun editor_new() = SampleDay(true).let { sample ->
        val state = EditorUiState(ActivityForm(dateEpochDay = sample.today.toEpochDay()), today = sample.today)
        compose.snapBothThemes("editor_new") { Editor(state) }
    }

    @Test
    @Config(qualifiers = "pt-rBR-$PHONE_TALL")
    fun editor_edit() = SampleDay(true).let { sample ->
        val form = ActivityForm(
            name = "Treino", minuteOfDay = 420, endMinute = 490, days = setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY), dateEpochDay = sample.today.toEpochDay(),
            description = "Peito e tríceps", imagePath = sample.activities[1].imagePath,
        )
        compose.snapBothThemes("editor_edit") { Editor(EditorUiState(form, isNew = false, today = sample.today)) }
    }

    @Test
    @Config(qualifiers = "w360dp-h1300dp-xhdpi")
    fun editor_problems() = SampleDay(false).let { sample ->
        val form = ActivityForm(minuteOfDay = 13 * 60 + 5, endMinute = 13 * 60 + 5, days = emptySet(), link = "not a link", dateEpochDay = sample.today.toEpochDay())
        compose.snapBothThemes("editor_problems") { Editor(EditorUiState(form, today = sample.today, refusals = 1, photoFailed = true), is24Hour = false) }
    }

    /** Narrow phone with the largest font: the end goes below the start. */
    @Test
    @Config(qualifiers = "pt-rBR-w320dp-h1200dp-xhdpi")
    fun editor_largeFont() = SampleDay(true).let { sample ->
        val form = ActivityForm(name = "Dormir", minuteOfDay = 1350, endMinute = 390, dateEpochDay = sample.today.toEpochDay())
        compose.snapBothThemes("editor_large_font") {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.6f)) { Editor(EditorUiState(form, today = sample.today), is24Hour = false) }
        }
    }

    @Test
    fun editor_once() = SampleDay(true).let { sample ->
        val form = ActivityForm(name = "Dentista", minuteOfDay = 600, weekly = false, dateEpochDay = sample.today.plusDays(1).toEpochDay(), remind = false)
        compose.snapBothThemes("editor_once") { Editor(EditorUiState(form, today = sample.today)) }
    }

    @Test
    fun settings() = compose.snapBothThemes("settings") {
        SettingsContent(SettingsUiState(system = SystemStatus(notificationsEnabled = true, batteryUnrestricted = false)), {}, {}, {}, {}, onBack = {})
    }
}
