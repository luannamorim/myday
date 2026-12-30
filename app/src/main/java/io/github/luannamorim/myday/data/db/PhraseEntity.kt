package io.github.luannamorim.myday.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import io.github.luannamorim.myday.domain.model.Phrase

/** Since schema 3. */
@Entity(tableName = "phrase")
data class PhraseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val shownOrder: Long = 0,
)

fun PhraseEntity.toModel() = Phrase(id, text, shownOrder)
