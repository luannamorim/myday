package io.github.luannamorim.myday.data.repository

import io.github.luannamorim.myday.data.db.PhraseDao
import io.github.luannamorim.myday.data.db.PhraseEntity
import io.github.luannamorim.myday.data.db.toModel
import io.github.luannamorim.myday.domain.model.Phrase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** The user's phrases and which one is on screen. */
@Singleton
class PhraseRepository @Inject constructor(
    private val dao: PhraseDao,
    private val backup: BackupTrigger,
) {
    /** Oldest first. */
    val phrases: Flow<List<Phrase>> = dao.observeAll().map { rows -> rows.map { it.toModel() } }.distinctUntilChanged()

    /** Null when there is none. */
    val current: Flow<Phrase?> = phrases.map { list -> list.maxByOrNull { it.shownOrder } }.distinctUntilChanged()

    /** Another phrase, repeating one only after all the others. Not worth a backup by itself. */
    suspend fun showNext() = dao.showNext()

    /** Adds a phrase ([id] == 0) or changes its text; blank text is ignored. */
    suspend fun save(id: Long, text: String) {
        val trimmed = text.trim().ifEmpty { return }
        if (id == 0L) dao.insert(PhraseEntity(text = trimmed)) else dao.setText(id, trimmed)
        backup.onDataChanged()
    }

    suspend fun delete(id: Long) {
        dao.delete(id)
        backup.onDataChanged()
    }
}
