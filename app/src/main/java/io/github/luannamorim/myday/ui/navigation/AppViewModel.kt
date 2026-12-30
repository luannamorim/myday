package io.github.luannamorim.myday.ui.navigation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.luannamorim.myday.core.time.TimeSource
import io.github.luannamorim.myday.data.prefs.SettingsRepository
import io.github.luannamorim.myday.data.repository.PhraseRepository
import io.github.luannamorim.myday.di.ApplicationScope
import io.github.luannamorim.myday.domain.model.AppSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** App-wide state: the settings (theme) and when the line has to go back to today. */
@HiltViewModel
class AppViewModel @Inject constructor(
    private val saved: SavedStateHandle,
    private val time: TimeSource,
    settings: SettingsRepository,
    private val phrases: PhraseRepository,
    @ApplicationScope private val appScope: CoroutineScope,
) : ViewModel() {

    val settings: StateFlow<AppSettings?> = settings.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _showToday = MutableStateFlow(false)

    /** True until the line has moved to today and to the current time ([todayShown]). */
    val showToday: StateFlow<Boolean> = _showToday.asStateFlow()

    fun requestToday() {
        _showToday.value = true
    }

    fun todayShown() {
        _showToday.value = false
    }

    /** The next opening already finds another phrase, instead of changing it in front of the user. */
    fun onBackground() {
        saved[LEFT_AT] = time.now().wallMs
        appScope.launch { phrases.showNext() }
    }

    /** Coming back after a while opens on today, like a fresh start (it survives the process being killed). */
    fun onForeground() {
        val leftAt = saved.get<Long>(LEFT_AT) ?: return
        saved[LEFT_AT] = null
        if (time.now().wallMs - leftAt !in 0 until BACK_TO_TODAY_MS) requestToday()
    }

    companion object {
        const val BACK_TO_TODAY_MS = 2 * 60_000L
        private const val LEFT_AT = "left_at_ms"
    }
}
