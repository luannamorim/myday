package io.github.luannamorim.myday.domain.model

/** Something the user wrote to read on the Today screen. */
data class Phrase(
    val id: Long = 0,
    val text: String,
    /** Grows with every phrase shown: the highest is on screen, 0 was never shown. */
    val shownOrder: Long = 0,
)
