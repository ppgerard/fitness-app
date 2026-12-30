package io.github.ppgerard.mevsme.ui

import android.content.Context
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ppgerard.mevsme.Language
import io.github.ppgerard.mevsme.LanguageChoice
import io.github.ppgerard.mevsme.gym.Exercise
import io.github.ppgerard.mevsme.gym.ui.ScreenTest
import io.github.ppgerard.mevsme.language
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FrenchTest : ScreenTest() {
    @After fun english() { LanguageChoice(ApplicationProvider.getApplicationContext()).chosen = null; language = Language.ENGLISH }

    @Test fun `the pages change as soon as the language does`() {
        language = Language.FRENCH
        waitFor("Pas encore de programme")
        listOf("Course" to "Pas encore de course", "Natation" to "Pas encore de nage", "Historique" to "Pas encore de séance faite", "Corps" to "Noter une douleur", "Exercices" to "Tous").forEach { (tab, page) -> tap(tab); waitFor(page) }
        tap("Séance")
        tap("Commencer une séance vide")
        waitFor("Séance libre")
        waitFor("Pas encore d’exercice")
        tapIcon("Retour")
        waitFor("Reprendre")
        language = Language.ENGLISH
        waitFor("Resume")
        waitFor("Free workout")
    }

    @Test fun `an accent changes neither the order nor the search`() {
        runBlocking { listOf("Face pull", "Écarté poulie", "Développé couché").forEach { gym.insert(Exercise(name = it)) } }
        tap("Exercises")
        waitFor("Écarté poulie")
        val tops = listOf("Développé couché", "Écarté poulie", "Face pull").map { screen.onNodeWithText(it).getUnclippedBoundsInRoot().top }
        assertEquals(tops.sorted(), tops)
        screen.onNode(hasSetTextAction()).performTextInput("ecarte")
        waitGone("Face pull")
        waitFor("Écarté poulie")
    }

    @Test fun `the language is chosen in the settings`() {
        tapIcon("Settings")
        waitFor("Language")
        screen.onNodeWithText("Français").performScrollTo().performClick()
        screen.waitUntil(5_000) { language == Language.FRENCH }
        assertEquals("Known before the next start", Language.FRENCH, LanguageChoice(ApplicationProvider.getApplicationContext<Context>()).chosen)
    }
}
