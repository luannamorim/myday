package io.github.luannamorim.myday.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.luannamorim.myday.testutil.TestEnv
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class PhraseRepositoryTest {
    private val env = TestEnv()
    private val phrases = env.phrases

    @After fun tearDown() = env.close()

    private suspend fun shown() = phrases.current.first()?.text

    private suspend fun next(): String? {
        phrases.showNext()
        return shown()
    }

    @Test
    fun aPhraseRepeats_onlyAfterAllTheOthers() = runBlocking {
        val all = listOf("a", "b", "c", "d", "e")
        all.forEach { phrases.save(0, it) }
        val seen = listOf(shown()) + List(14) { next() }
        seen.windowed(5).forEach { assertEquals("$seen", all.toSet(), it.toSet()) }
    }

    @Test
    fun aNewPhrase_isTheNextOne_andDoesNotReplaceTheOneOnScreen() = runBlocking {
        listOf("a", "b").forEach { phrases.save(0, it) }
        repeat(3) { next() }
        val before = shown()
        phrases.save(0, "new")
        assertEquals(before, shown())
        assertEquals("new", next())
    }

    @Test
    fun noneOrOne_staysAsItIs() = runBlocking {
        assertNull(next())
        phrases.save(0, "  only ")
        assertEquals("only", next())
        phrases.save(0, "   ")
        assertEquals(1, phrases.phrases.first().size)
    }

    @Test
    fun edit_keepsTheTurn_andDeletingTheOneOnScreenShowsAnother() = runBlocking {
        listOf("a", "b").forEach { phrases.save(0, it) }
        next()
        val current = phrases.current.first()!!
        phrases.save(current.id, "changed")
        assertEquals("changed", shown())
        val changes = env.changes
        phrases.delete(current.id)
        assertEquals(changes + 1, env.changes)
        assertEquals(1, phrases.phrases.first().size)
        assertEquals(phrases.phrases.first().single().text, shown())
        // Showing another one is not something to back up.
        phrases.showNext()
        assertEquals(changes + 1, env.changes)
    }
}
