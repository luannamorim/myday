package io.github.luannamorim.myday

import android.Manifest
import android.app.Application
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The real app from end to end: add an activity, see it on the line, delete it. */
@OptIn(ExperimentalTestApi::class)
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = HiltTestApplication::class, sdk = [36], qualifiers = "pt-rBR-w411dp-h891dp-xxhdpi")
class ActivityFlowTest {
    @get:Rule(order = 0) val hiltRule = HiltAndroidRule(this)

    /** Granted before the activity starts, so saving doesn't stop at the permission dialog. */
    @get:Rule(order = 1)
    val permission = object : ExternalResource() {
        override fun before() = shadowOf(ApplicationProvider.getApplicationContext<Application>()).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    }

    @get:Rule(order = 2) val compose = createAndroidComposeRule<MainActivity>()

    @Before fun setUp() = hiltRule.inject()

    @Test
    fun addSeeEditDelete() {
        compose.waitUntilAtLeastOneExists(hasContentDescription("Nova atividade"), 10_000)
        compose.onNodeWithContentDescription("Nova atividade").performClick()
        // Saving without a name points at the field and stays.
        compose.waitUntilAtLeastOneExists(hasText("Salvar atividade"), 5_000)
        compose.onNodeWithText("Salvar atividade").performClick()
        compose.onNodeWithText("Dê um nome para a atividade").assertIsDisplayed()

        compose.onNodeWithText("Nome").performTextInput("Regar as plantas")
        compose.onNodeWithText("Salvar atividade").performClick()
        compose.waitUntilDoesNotExist(hasText("Salvar atividade"), 5_000)
        compose.waitUntilAtLeastOneExists(hasText("Regar as plantas"), 5_000)

        compose.onNodeWithText("Atividades").performClick()
        compose.waitUntilAtLeastOneExists(hasText("08:00"), 5_000)
        compose.onNodeWithText("Regar as plantas").performClick()
        compose.waitUntilAtLeastOneExists(hasText("Editar atividade"), 5_000)
        compose.onNodeWithText("Excluir atividade").performScrollTo().performClick()
        compose.onNodeWithText("Excluir").performClick()
        compose.waitUntilAtLeastOneExists(hasText("Nenhuma atividade ainda"), 5_000)
    }
}
