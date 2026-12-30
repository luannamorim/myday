package io.github.luannamorim.myday.ui.feature.editor

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.luannamorim.myday.core.time.TimeSource
import io.github.luannamorim.myday.data.images.ImageKind
import io.github.luannamorim.myday.data.images.ImageStore
import io.github.luannamorim.myday.data.repository.ActivityRepository
import io.github.luannamorim.myday.di.ApplicationScope
import io.github.luannamorim.myday.domain.day.DaySchedule
import io.github.luannamorim.myday.domain.day.LinkInput
import io.github.luannamorim.myday.domain.model.DayActivity
import io.github.luannamorim.myday.domain.model.SkippedTime
import io.github.luannamorim.myday.domain.model.TimeSlot
import io.github.luannamorim.myday.ui.navigation.ActivityEditorRoute
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

/** What is typed in the editor. Both ways of scheduling are kept, so switching between them loses nothing. */
@Serializable
data class ActivityForm(
    val name: String = "",
    /** In the order they were added; there is always one. */
    val times: List<TimeSlot> = listOf(TimeSlot(8 * 60)),
    val weekly: Boolean = true,
    val days: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    val dateEpochDay: Long,
    val description: String = "",
    val link: String = "",
    val imagePath: String? = null,
    val remind: Boolean = true,
) {
    val date: LocalDate get() = LocalDate.ofEpochDay(dateEpochDay)

    val problems: Set<FormProblem>
        get() = buildSet {
            if (name.isBlank()) add(FormProblem.NAME)
            if (times.indices.any { timeProblem(it) != null }) add(FormProblem.TIMES)
            if (weekly && days.isEmpty()) add(FormProblem.DAYS)
            if (!LinkInput.isValid(link)) add(FormProblem.LINK)
        }

    /** What is wrong with one of the [times]; a repeated start is pointed out on the later one. */
    fun timeProblem(index: Int): TimeProblem? {
        val time = times[index]
        return when {
            time.end == time.start -> TimeProblem.SAME_END
            times.take(index).any { it.start == time.start } -> TimeProblem.REPEATED
            else -> null
        }
    }

    fun withTime(index: Int, time: TimeSlot) = copy(times = times.toMutableList().also { it[index] = time })

    fun withoutTime(index: Int) = copy(times = times.filterIndexed { i, _ -> i != index })

    /** One more, as long as the last one. */
    fun plusTimeAt(minute: Int) = copy(times = times + times.last().startingAt(minute))

    fun toActivity(id: Long) = DayActivity(
        id = id,
        name = name.trim(),
        minuteOfDay = times.minBy { it.start }.start,
        days = if (weekly) days else emptySet(),
        date = if (weekly) null else date,
        description = description.trim().ifEmpty { null },
        link = LinkInput.normalize(link),
        imagePath = imagePath,
        remind = remind,
        endMinute = times.minBy { it.start }.end,
        moreTimes = times.sortedBy { it.start }.drop(1),
    )
}

/** In the order they appear on the screen. */
enum class FormProblem { NAME, TIMES, DAYS, LINK }

enum class TimeProblem { SAME_END, REPEATED }

data class EditorUiState(
    /** Null while an existing activity is being read. */
    val form: ActivityForm? = null,
    val isNew: Boolean = true,
    val today: LocalDate = LocalDate.ofEpochDay(0),
    /** Its times that are off on a single day, from today on. */
    val skipped: List<SkippedTime> = emptyList(),
    val changed: Boolean = false,
    /** Grows on every refused save: problems are shown from the first one on. */
    val refusals: Int = 0,
    val importing: Boolean = false,
    val photoFailed: Boolean = false,
    val finished: Boolean = false,
) {
    val problems: Set<FormProblem> get() = if (refusals > 0) form?.problems.orEmpty() else emptySet()
}

@HiltViewModel
class ActivityEditorViewModel @Inject constructor(
    private val saved: SavedStateHandle,
    private val repository: ActivityRepository,
    private val images: ImageStore,
    @ApplicationScope private val appScope: CoroutineScope,
    time: TimeSource,
) : ViewModel() {
    private val route = saved.toRoute<ActivityEditorRoute>()
    private val today = Instant.ofEpochMilli(time.now().wallMs).atZone(time.zone()).toLocalDate()

    /** The form as it was opened: tells what changed and which photo belongs to the saved activity. */
    private var original: ActivityForm? = restore(KEY_ORIGINAL)
    private val _state = MutableStateFlow(EditorUiState(isNew = route.activityId == null, today = today))
    val state: StateFlow<EditorUiState> = _state.asStateFlow()

    private var stored = false
    private var busy = false

    init {
        if (route.activityId != null) {
            viewModelScope.launch {
                repository.activities.collect { all ->
                    val activity = all.firstOrNull { it.id == route.activityId }
                    val starts = activity?.times.orEmpty().map { it.start }
                    val skipped = activity?.skipped.orEmpty().filter { !it.date.isBefore(today) && it.minuteOfDay in starts && DaySchedule.occursOn(activity!!, it.date) }
                    _state.update { it.copy(skipped = skipped.sortedWith(compareBy({ it.date }, { it.minuteOfDay }))) }
                }
            }
        }
        val draft: ActivityForm? = restore(KEY_FORM)
        when {
            original != null && draft != null -> show(draft)
            route.activityId == null -> open(ActivityForm(dateEpochDay = route.dateEpochDay ?: today.toEpochDay()))
            else -> viewModelScope.launch {
                val activity = repository.get(route.activityId)
                if (activity == null) {
                    _state.update { it.copy(finished = true) }
                } else {
                    open(activity.toForm())
                }
            }
        }
    }

    /** Undoes "Only today off" right away; it isn't part of what [save] stores. */
    fun bringBack(time: SkippedTime) {
        val id = route.activityId ?: return
        viewModelScope.launch { repository.bringBack(id, time) }
    }

    fun edit(change: (ActivityForm) -> ActivityForm) {
        show(change(_state.value.form ?: return))
    }

    /** Copies the picked photo into the app; the one picked before it (never saved) is dropped. */
    fun setPhoto(uri: Uri) {
        if (_state.value.form == null) return
        _state.update { it.copy(importing = true, photoFailed = false) }
        viewModelScope.launch {
            try {
                val path = images.import(uri, ImageKind.ACTIVITY)
                replacePhoto(path)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.update { it.copy(photoFailed = true) }
            } finally {
                _state.update { it.copy(importing = false) }
            }
        }
    }

    fun removePhoto() = replacePhoto(null)

    /** False (and the problems are shown) when something is missing. */
    fun validate(): Boolean {
        val ok = _state.value.form?.problems?.isEmpty() == true
        if (!ok) _state.update { it.copy(refusals = it.refusals + 1) }
        return ok
    }

    fun save() {
        val form = _state.value.form ?: return
        if (busy || _state.value.importing || !validate()) return
        busy = true
        viewModelScope.launch {
            repository.save(form.toActivity(route.activityId ?: 0))
            stored = true
            _state.update { it.copy(finished = true) }
        }
    }

    fun delete() {
        val id = route.activityId ?: return
        if (busy) return
        busy = true
        viewModelScope.launch {
            repository.delete(id)
            _state.update { it.copy(finished = true) }
        }
    }

    override fun onCleared() {
        if (!stored) dropDraftPhoto()
    }

    private fun open(form: ActivityForm) {
        original = form
        saved[KEY_ORIGINAL] = Json.encodeToString(form)
        show(form)
    }

    private fun show(form: ActivityForm) {
        saved[KEY_FORM] = Json.encodeToString(form)
        _state.update { it.copy(form = form, changed = form != original) }
    }

    private fun replacePhoto(path: String?) {
        dropDraftPhoto()
        edit { it.copy(imagePath = path) }
    }

    /** Deletes the photo in the form unless it belongs to the saved activity. */
    private fun dropDraftPhoto() {
        val draft = _state.value.form?.imagePath ?: return
        if (draft != original?.imagePath) appScope.launch { images.delete(draft) }
    }

    private fun restore(key: String): ActivityForm? = saved.get<String>(key)?.let { runCatching { Json.decodeFromString<ActivityForm>(it) }.getOrNull() }

    private fun DayActivity.toForm() = ActivityForm(
        name = name,
        times = times,
        weekly = isRepeating,
        days = days.ifEmpty { DayOfWeek.entries.toSet() },
        dateEpochDay = (date ?: today).toEpochDay(),
        description = description.orEmpty(),
        link = link.orEmpty(),
        imagePath = imagePath,
        remind = remind,
    )

    private companion object {
        const val KEY_FORM = "form"
        const val KEY_ORIGINAL = "original"
    }
}
