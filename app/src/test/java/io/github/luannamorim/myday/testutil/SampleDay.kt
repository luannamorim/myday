package io.github.luannamorim.myday.testutil

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import io.github.luannamorim.myday.domain.model.DayActivity
import io.github.luannamorim.myday.domain.model.Phrase
import io.github.luannamorim.myday.domain.model.TimeSlot
import kotlinx.coroutines.Dispatchers
import java.io.File
import java.time.DayOfWeek
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SATURDAY
import java.time.DayOfWeek.SUNDAY
import java.time.DayOfWeek.THURSDAY
import java.time.DayOfWeek.TUESDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.LocalDate

/** A made-up routine with photos (public domain and CC0, see docs/PHOTO_CREDITS.md), used by the screenshots. */
class SampleDay(private val portuguese: Boolean) {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    val today: LocalDate = LocalDate.parse("2026-12-29")

    private fun text(pt: String, en: String) = if (portuguese) pt else en

    private fun photo(name: String): String {
        val relative = "images/activities/$name.jpg"
        val file = File(context.filesDir, relative)
        file.parentFile!!.mkdirs()
        SampleDay::class.java.getResourceAsStream("/photos/$name.jpg")!!.use { input -> file.outputStream().use { input.copyTo(it) } }
        return relative
    }

    val activities: List<DayActivity> = listOf(
        DayActivity(1, text("Acordar", "Wake up"), 6 * 60 + 30, EVERY_DAY, description = text("Copo de água antes do café", "A glass of water before coffee"), imagePath = photo("sunrise")),
        DayActivity(2, text("Treino", "Workout"), 7 * 60, setOf(TUESDAY, THURSDAY, SATURDAY), description = text("Peito e tríceps", "Chest and triceps"), imagePath = photo("gym"), endMinute = 8 * 60 + 10, moreTimes = listOf(TimeSlot(18 * 60 + 30, 19 * 60 + 15))),
        DayActivity(3, text("Trabalho", "Work"), 9 * 60, setOf(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY), description = text("Começar pela tarefa mais difícil", "Hardest task first"), endMinute = 17 * 60),
        DayActivity(4, text("Almoço", "Lunch"), 12 * 60 + 30, EVERY_DAY, imagePath = photo("lunch"), endMinute = 13 * 60 + 30),
        DayActivity(5, text("Reunião do projeto", "Project meeting"), 15 * 60, setOf(TUESDAY), link = "https://meet.example.com/project"),
        DayActivity(6, text("Café e leitura", "Coffee and a book"), 17 * 60 + 30, setOf(TUESDAY, THURSDAY, SATURDAY, SUNDAY), imagePath = photo("coffee")),
        DayActivity(7, text("Dentista", "Dentist"), 10 * 60, date = today.plusDays(1), endMinute = 11 * 60),
        DayActivity(8, text("Dormir", "Sleep"), 22 * 60 + 30, DayOfWeek.entries.toSet(), description = text("Celular longe da cama", "Phone away from the bed"), endMinute = 6 * 60 + 30),
    )

    val phrases: List<Phrase> = listOf(
        text("Um dia de cada vez, mas todo dia.", "One day at a time, but every day."),
        text("Começa pequeno, mas começa.", "Start small, but start."),
        text("Feito é melhor que perfeito.", "Done is better than perfect."),
        text("Descansar também é parte do plano.", "Resting is part of the plan too."),
    ).mapIndexed { index, text -> Phrase(index + 1L, text) }

    companion object {
        /** Loads the photos right away, so captures don't race with Coil's threads. */
        @OptIn(DelicateCoilApi::class)
        fun loadPhotosSynchronously() {
            val context = ApplicationProvider.getApplicationContext<Context>()
            SingletonImageLoader.setUnsafe(
                ImageLoader.Builder(context)
                    .mainCoroutineContext(Dispatchers.Unconfined)
                    .interceptorCoroutineContext(Dispatchers.Unconfined)
                    .fetcherCoroutineContext(Dispatchers.Unconfined)
                    .decoderCoroutineContext(Dispatchers.Unconfined)
                    .build(),
            )
        }
    }
}
