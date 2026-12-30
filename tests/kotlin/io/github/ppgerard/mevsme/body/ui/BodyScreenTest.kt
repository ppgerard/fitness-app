package io.github.ppgerard.mevsme.body.ui

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ppgerard.mevsme.body.BodyWeight
import io.github.ppgerard.mevsme.data.WeightUnit.KG
import io.github.ppgerard.mevsme.data.WeightUnit.LB
import io.github.ppgerard.mevsme.gym.ui.ScreenTest
import io.github.ppgerard.mevsme.ui.long
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BodyScreenTest : ScreenTest() {
    private fun type(text: String) = screen.onNodeWithContentDescription("Weight").performTextReplacement(text)
    private fun weights() = runBlocking { db.body().observeWeights().first() }

    @Test fun `a weight is entered, corrected and deleted, and its curve shows`() {
        tap("Body")
        tap("Enter weight")
        waitFor("Weight of the day")
        type("0")
        screen.onNodeWithText("Save").assertIsNotEnabled()
        type("72,4")
        tap("Save")
        waitFor("72.4 kg")
        runBlocking { db.body().save(BodyWeight(today.minusDays(10), 160.0, LB)) } // another unit: on the same curve, in kg
        screen.waitUntil(5_000) { runCatching { screen.onNodeWithContentDescription("Chart of 2 values, from 72.6 kg to 72.4 kg").assertExists() }.isSuccess }

        tap("Enter weight")
        waitFor("Correct the weight") // one a day
        type("73")
        tap("Save")
        waitFor("73 kg")
        assertEquals(listOf(BodyWeight(today, 73.0, KG), BodyWeight(today.minusDays(10), 160.0, LB)), weights())

        tap("Enter weight")
        waitFor("72.6 kg") // 160 lb
        tap(today.minusDays(10).long())
        waitFor("72.6")
        tap("Save")
        waitFor("Enter weight")
        assertEquals("Left as it was shown, it stays the one that was typed", BodyWeight(today.minusDays(10), 160.0, LB), weights().last())
        tap("Enter weight")
        tap(today.minusDays(10).long())
        type("73.5")
        tap("Save")
        waitFor("Enter weight")
        assertEquals("Typed in kg, as it was shown", BodyWeight(today.minusDays(10), 73.5, KG), weights().last())

        tap("Enter weight")
        tapIcon("Delete the weight of ${today.long()}")
        tap("Delete")
        waitGone("73 kg")
        assertEquals(listOf(73.5), weights().map { it.weight })
        assertEquals(1, screen.onAllNodesWithText("73.5 kg").fetchSemanticsNodes().size)
    }
}
