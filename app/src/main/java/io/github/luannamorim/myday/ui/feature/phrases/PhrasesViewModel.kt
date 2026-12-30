package io.github.luannamorim.myday.ui.feature.phrases

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.luannamorim.myday.data.repository.PhraseRepository
import io.github.luannamorim.myday.domain.model.Phrase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PhrasesViewModel @Inject constructor(private val repository: PhraseRepository) : ViewModel() {
    /** Null until loaded. */
    val phrases: StateFlow<List<Phrase>?> = repository.phrases.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** [id] 0 adds. */
    fun save(id: Long, text: String) {
        viewModelScope.launch { repository.save(id, text) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { repository.delete(id) }
    }
}
