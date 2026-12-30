package io.github.luannamorim.myday.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import io.github.luannamorim.myday.domain.day.DaySchedule
import io.github.luannamorim.myday.domain.model.DayActivity
import io.github.luannamorim.myday.domain.model.SkippedTime
import io.github.luannamorim.myday.domain.model.TimeSlot
import io.github.luannamorim.myday.testutil.EVERY_DAY
import io.github.luannamorim.myday.testutil.PHONE
import io.github.luannamorim.myday.testutil.PHONE_TALL
import io.github.luannamorim.myday.testutil.SCREENSHOT_DIR
import io.github.luannamorim.myday.testutil.SampleDay
import io.github.luannamorim.myday.testutil.snapBothThemes
import io.github.luannamorim.myday.ui.feature.activities.ActivitiesContent
import io.github.luannamorim.myday.ui.feature.activities.ActivitiesUiState
import io.github.luannamorim.myday.ui.feature.editor.ActivityEditorContent
import io.github.luannamorim.myday.ui.feature.editor.ActivityForm
import io.github.luannamorim.myday.ui.feature.editor.EditorUiState
import io.github.luannamorim.myday.ui.feature.phrases.PhraseForm
import io.github.luannamorim.myday.ui.feature.phrases.PhrasesContent
import io.github.luannamorim.myday.ui.feature.settings.SettingsContent
import io.github.luannamorim.myday.ui.feature.settings.SettingsUiState
import io.github.luannamorim.myday.ui.feature.settings.SystemStatus
import io.github.luannamorim.myday.ui.feature.today.ActivityDetailCard
import io.github.luannamorim.myday.ui.feature.today.TodayActions
import io.github.luannamorim.myday.ui.feature.today.TodayContent
import io.github.luannamorim.myday.ui.feature.today.TodayUiState
import io.github.luannamorim.myday.ui.theme.MyDayTheme
import java.time.DayOfWeek
import java.time.LocalTime
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Every screen in both themes; the images land in app/build/outputs/roborazzi with recordRoborazziDebug. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "pt-rBR-$PHONE")
class ScreenshotsTest {
    @get:Rule val compose = createComposeRule()

    @Before fun setUp() = SampleDay.loadPhotosSynchronously()

    private fun line(sample: SampleDay, time: String, activities: List<DayActivity> = sample.activities): TodayUiState {
        val now = sample.today.atTime(LocalTime.parse(time))
        return TodayUiState(sample.today, List(7) { DaySchedule.dayLine(activities, sample.today.plusDays(it.toLong()), now) }, sample.phrases.first())
    }

    @Composable
    private fun Today(state: TodayUiState, page: Int = 0) = TodayContent(
        state, TodayActions(),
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
            name = "Workout", times = listOf(TimeSlot(420, 490), TimeSlot(1110, 1155)), days = setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY), dateEpochDay = sample.today.toEpochDay(),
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
            name = "Treino", times = listOf(TimeSlot(420, 490), TimeSlot(1110, 1155)), days = setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY), dateEpochDay = sample.today.toEpochDay(),
            description = "Peito e tríceps", imagePath = sample.activities[1].imagePath,
        )
        compose.snapBothThemes("editor_edit") { Editor(EditorUiState(form, isNew = false, today = sample.today, skipped = listOf(SkippedTime(sample.today, 420)))) }
    }

    @Test
    @Config(qualifiers = "w360dp-h1300dp-xhdpi")
    fun editor_problems() = SampleDay(false).let { sample ->
        val form = ActivityForm(times = listOf(TimeSlot(785, 785), TimeSlot(785)), days = emptySet(), link = "not a link", dateEpochDay = sample.today.toEpochDay())
        compose.snapBothThemes("editor_problems") { Editor(EditorUiState(form, today = sample.today, refusals = 1, photoFailed = true), is24Hour = false) }
    }

    /** Narrow phone with the largest font: the end goes below the start. */
    @Test
    @Config(qualifiers = "pt-rBR-w320dp-h1200dp-xhdpi")
    fun editor_largeFont() = SampleDay(true).let { sample ->
        val form = ActivityForm(name = "Dormir", times = listOf(TimeSlot(1350, 390), TimeSlot(840)), dateEpochDay = sample.today.toEpochDay())
        compose.snapBothThemes("editor_large_font") {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.6f)) { Editor(EditorUiState(form, today = sample.today), is24Hour = false) }
        }
    }

    @Test
    fun editor_once() = SampleDay(true).let { sample ->
        val form = ActivityForm(name = "Dentista", times = listOf(TimeSlot(600)), weekly = false, dateEpochDay = sample.today.plusDays(1).toEpochDay(), remind = false)
        compose.snapBothThemes("editor_once") { Editor(EditorUiState(form, today = sample.today)) }
    }

    @Test
    fun settings() = compose.snapBothThemes("settings") {
        SettingsContent(SettingsUiState(system = SystemStatus(notificationsEnabled = true, batteryUnrestricted = false)), {}, {}, {}, {}, onBack = {})
    }

    /** The activity from the user's report, early, halfway and near the end; and one that takes no room by itself. */
    @Test
    fun running() = SampleDay(true).let { sample ->
        val wake = DayActivity(1, "wake up", 420, EVERY_DAY)
        val flow = DayActivity(2, "flow", 450, EVERY_DAY, description = "testenjn\nbn.n", link = "https://google.com", imagePath = sample.activities[1].imagePath, endMinute = 720)
        var state by mutableStateOf(line(sample, "07:47", listOf(wake, flow)))
        compose.setContent { MyDayTheme { Box(Modifier.background(MyDayTheme.colors.background)) { Today(state) } } }
        fun snap(name: String, time: String, vararg items: DayActivity) {
            state = line(sample, time, items.toList())
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("$SCREENSHOT_DIR/running_$name.png")
        }
        snap("start", "07:47", wake, flow)
        snap("middle", "09:45", wake, flow)
        snap("end", "11:40", wake, flow)
        snap("small", "11:40", wake, flow.copy(description = null, link = null, imagePath = null))
        val work = DayActivity(3, "Trabalho", 540, EVERY_DAY, endMinute = 1080)
        val pill = DayActivity(4, "Remédio", 840, EVERY_DAY, description = "Com comida")
        snap("nested", "10:40", work, pill)
        snap("nested_after", "16:00", work, pill)
        snap("past_midnight", "23:10", DayActivity(5, "Dormir", 1350, EVERY_DAY, endMinute = 390))
    }

    /** 12-hour clock with the largest font on a narrow phone: the three times of a small card. */
    @Test
    @Config(qualifiers = "w320dp-h900dp-xhdpi")
    fun running_largeFont() = SampleDay(false).let { sample ->
        val state = line(sample, "07:47", listOf(DayActivity(2, "flow", 450, EVERY_DAY, endMinute = 720), DayActivity(3, "Work", 780, EVERY_DAY, endMinute = 1080)))
        compose.snapBothThemes("running_large_font") {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.6f)) { Today(state) }
        }
    }

    @Test
    fun detail() = SampleDay(true).let { sample ->
        val gym = sample.activities[1].copy(description = "Peito e tríceps. Supino 4x10, crucifixo 3x12 e tríceps na corda 3x15. Levar a garrafa de água e a toalha.", link = "https://youtube.com/x")
        compose.snapBothThemes("detail") {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                ActivityDetailCard(gym, {}, {})
                ActivityDetailCard(sample.activities[0].copy(imagePath = null), {}, {})
                ActivityDetailCard(DayActivity(1, "Remédio", 840), {}, {})
            }
        }
    }

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun menu() = line(SampleDay(true), "10:40").let { s ->
        compose.setContent { MyDayTheme { Box(Modifier.background(MyDayTheme.colors.background)) { Today(s) } } }
        compose.onNodeWithText("Almoço").performTouchInput { longClick() }
        compose.waitForIdle()
        captureScreenRoboImage("$SCREENSHOT_DIR/menu_dark.png")
    }

    @Test
    fun phrases() = SampleDay(true).let { sample -> compose.snapBothThemes("phrases") { PhrasesContent(sample.phrases, { _, _ -> }, {}, {}) } }

    @Test
    fun phrase_form() = compose.snapBothThemes("phrase_form") {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            PhraseForm("", {}, null, {})
            PhraseForm("Um dia de cada vez, mas todo dia.", {}, {}, {})
        }
    }

    @Test
    fun phrases_empty() = compose.snapBothThemes("phrases_empty") { PhrasesContent(emptyList(), { _, _ -> }, {}, {}) }

    /** Lying down: no phrase, so the line keeps some room. */
    @Test
    @Config(qualifiers = "pt-rBR-w891dp-h411dp-xhdpi")
    fun today_landscape() = line(SampleDay(true), "10:40").let { s -> compose.snapBothThemes("today_landscape") { Today(s) } }

    @Test
    fun today_noPhrase() = line(SampleDay(true), "06:45").copy(phrase = null).let { s -> compose.snapBothThemes("today_no_phrase") { Today(s) } }
}
