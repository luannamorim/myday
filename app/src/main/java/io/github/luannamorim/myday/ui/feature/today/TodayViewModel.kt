package io.github.luannamorim.myday.ui.feature.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.luannamorim.myday.core.time.TimeSource
import io.github.luannamorim.myday.data.repository.ActivityRepository
import io.github.luannamorim.myday.data.repository.PhraseRepository
import io.github.luannamorim.myday.domain.day.DayLine
import io.github.luannamorim.myday.domain.day.DaySchedule
import io.github.luannamorim.myday.domain.model.DayActivity
import io.github.luannamorim.myday.domain.model.Phrase
import io.github.luannamorim.myday.domain.model.SkippedTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

/** Today and the next days; [days] always starts today. [phrase] is null when the user has none. */
data class TodayUiState(val today: LocalDate, val days: List<DayLine>, val phrase: Phrase? = null)

/** One time of an activity just taken off a day, which can still be undone. */
data class JustSkipped(val activity: DayActivity, val date: LocalDate) {
    val time: SkippedTime get() = SkippedTime(date, activity.minuteOfDay)
}

@HiltViewModel
class TodayViewModel @Inject constructor(
    private val repository: ActivityRepository,
    private val phrases: PhraseRepository,
    private val time: TimeSource,
) : ViewModel() {

    /** Ticks at every full minute while the screen is visible (and right away when it comes back). */
    private val clock: Flow<LocalDateTime> = flow {
        while (true) {
            val now = now()
            emit(now)
            delay(DaySchedule.millisToNextMinute(now))
        }
    }

    /** Null until the activities are loaded, so the screen doesn't flash "nothing today". */
    val state: StateFlow<TodayUiState?> = combine(repository.activities, clock, phrases.current) { activities, now, phrase ->
        val today = now.toLocalDate()
        TodayUiState(today, List(DAYS) { DaySchedule.dayLine(activities, today.plusDays(it.toLong()), now) }, phrase)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _justSkipped = MutableStateFlow<JustSkipped?>(null)
    val justSkipped: StateFlow<JustSkipped?> = _justSkipped.asStateFlow()

    /** Takes this one time of [activity] off [date] only. */
    fun skip(activity: DayActivity, date: LocalDate) {
        val skipped = JustSkipped(activity, date)
        viewModelScope.launch {
            repository.skip(activity.id, skipped.time)
            _justSkipped.value = skipped
        }
    }

    fun undo(skipped: JustSkipped) {
        viewModelScope.launch { repository.bringBack(skipped.activity.id, skipped.time) }
    }

    /** Undoing is no longer offered. */
    fun forget(skipped: JustSkipped) {
        _justSkipped.compareAndSet(skipped, null)
    }

    fun nextPhrase() {
        viewModelScope.launch { phrases.showNext() }
    }

    private fun now(): LocalDateTime = Instant.ofEpochMilli(time.now().wallMs).atZone(time.zone()).toLocalDateTime()

    companion object {
        /** Today plus the next six days. */
        const val DAYS = 7
    }
}
