package io.github.luannamorim.myday.ui.feature.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.luannamorim.myday.core.time.TimeSource
import io.github.luannamorim.myday.data.repository.ActivityRepository
import io.github.luannamorim.myday.domain.day.DayLine
import io.github.luannamorim.myday.domain.day.DaySchedule
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

/** Today and the next days; [days] always starts today. */
data class TodayUiState(val today: LocalDate, val days: List<DayLine>)

@HiltViewModel
class TodayViewModel @Inject constructor(
    repository: ActivityRepository,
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
    val state: StateFlow<TodayUiState?> = combine(repository.activities, clock) { activities, now ->
        val today = now.toLocalDate()
        TodayUiState(today, List(DAYS) { DaySchedule.dayLine(activities, today.plusDays(it.toLong()), now) })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun now(): LocalDateTime = Instant.ofEpochMilli(time.now().wallMs).atZone(time.zone()).toLocalDateTime()

    companion object {
        /** Today plus the next six days. */
        const val DAYS = 7
    }
}
