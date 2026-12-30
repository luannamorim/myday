package io.github.luannamorim.myday.ui.feature.phrases

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.luannamorim.myday.domain.model.Phrase
import io.github.luannamorim.myday.testutil.MainDispatcherRule
import io.github.luannamorim.myday.testutil.TestEnv
import io.github.luannamorim.myday.testutil.awaitUntil
import io.github.luannamorim.myday.ui.theme.MyDayTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "pt-rBR-w411dp-h891dp-xxhdpi")
class PhrasesContentTest {
    @get:Rule(order = 0) val main = MainDispatcherRule()
    @get:Rule(order = 1) val compose = createComposeRule()
    private val saved = mutableListOf<String>()
    private var deleted = 0

    private fun form(text: String, isNew: Boolean) = compose.setContent {
        MyDayTheme { PhraseForm(text, onSave = saved::add, onDelete = if (isNew) null else ({ deleted++ }), onDismiss = {}) }
    }

    @Test
    fun newPhrase_needsText_andCannotBeDeleted() {
        form("", isNew = true)
        compose.onNodeWithText("Salvar").assertIsNotEnabled()
        compose.onNodeWithText("Excluir").assertDoesNotExist()
        compose.onNode(hasSetTextAction()).performTextInput("Um dia de cada vez")
        compose.onNodeWithText("Salvar").performClick()
        assertEquals(listOf("Um dia de cada vez"), saved)
    }

    @Test
    fun existingPhrase_canBeChangedOrDeleted() {
        form("Feito é melhor que perfeito", isNew = false)
        compose.onNode(hasSetTextAction()).performTextReplacement("Feito")
        compose.onNodeWithText("Salvar").performClick()
        assertEquals(listOf("Feito"), saved)
        compose.onNodeWithText("Excluir").performClick()
        assertEquals(1, deleted)
    }

    @Test
    fun list_showsThem_orInvitesToWriteTheFirst() {
        compose.setContent { MyDayTheme { PhrasesContent(emptyList(), { _, _ -> }, {}, {}) } }
        compose.onNodeWithText("Nenhuma frase ainda").assertIsDisplayed()
    }

    @Test
    fun viewModel_addsChangesAndDeletes() = runBlocking {
        val env = TestEnv()
        val vm = PhrasesViewModel(env.phrases)
        vm.save(0, "a")
        val id = vm.phrases.awaitUntil { it?.size == 1 }!!.single().id
        vm.save(id, "b")
        assertEquals(listOf(Phrase(id, "b")), vm.phrases.awaitUntil { it?.singleOrNull()?.text == "b" })
        vm.delete(id)
        vm.phrases.awaitUntil { it?.isEmpty() == true }
        env.close()
    }
}
