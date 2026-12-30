package io.github.ppgerard.mevsme.gym.ui

import android.content.Context
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.gym.Exercise
import io.github.ppgerard.mevsme.gym.Muscle
import io.github.ppgerard.mevsme.ui.Screens
import io.github.ppgerard.mevsme.watch.IntervalsIcu
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.robolectric.annotation.Config

/** Goes through the screens as a user does, starting with an app that holds two exercises. */
@Config(qualifiers = "w393dp-h873dp") // a phone of today
abstract class ScreenTest {
    protected val screen = createAndroidComposeRule<ComponentActivity>()
    protected lateinit var db: AppDatabase
    protected val gym get() = db.gym()
    private val database = object : ExternalResource() {
        override fun before() {
            db = Room.inMemoryDatabaseBuilder<AppDatabase>(ApplicationProvider.getApplicationContext<Context>())
                .setDriver(AndroidSQLiteDriver()).build()
        }
        override fun after() = db.close()
    }
    /** The files another app shares with this one. */
    protected var shared by mutableStateOf(emptyList<Uri>())

    /** The account of a key. No test reaches the true website. */
    protected open fun website(key: String): IntervalsIcu = error("Not in this test")

    /** The website that tells the last version of the app. Null: none is asked. */
    protected open val releases: String? get() = null

    protected var today: LocalDate = LocalDate.now()
    /** The phone is put away, then taken out again. */
    protected fun leaveAndComeBack() = screen.activityRule.scenario.run { moveToState(Lifecycle.State.CREATED); moveToState(Lifecycle.State.RESUMED) }.let {}

    /** The database closes last, once no screen reads it. */
    @get:Rule val rules: RuleChain = RuleChain.outerRule(database).around(screen)

    @Before fun start() {
        runBlocking {
            gym.save(Exercise(name = "Bench press"), setOf(Muscle.CHEST), setOf(Muscle.TRICEPS))
            gym.save(Exercise(name = "Cable row"), setOf(Muscle.LATS), emptySet())
        }
        screen.setContent { Screens(db, { change -> runBlocking { change() } }, shared, { today }, ::website, releases) { shared = emptyList() } }
        waitFor("No routine yet")
    }

    /** A finger slides across the screen, [below] what is named, in dp: to the [right] to see what is before. */
    protected fun slide(from: SemanticsMatcher, right: Boolean, below: Int) {
        val y = screen.onNode(from).fetchSemanticsNode().boundsInRoot.center.y
        screen.onRoot().performTouchInput { Offset(width * if (right) 0.2f else 0.8f, y + below.dp.toPx()).let { start -> swipe(start, start.copy(x = width - start.x), 200) } }
        screen.waitForIdle()
    }

    protected fun waitFor(text: String, part: Boolean = false) = waitFor(hasText(text, substring = part))
    /** Fails with what is on the screen instead. */
    protected fun waitFor(what: SemanticsMatcher) = try {
        screen.waitUntil(5_000) { screen.onAllNodes(what).fetchSemanticsNodes().isNotEmpty() }
    } catch (_: ComposeTimeoutException) {
        val there = screen.onAllNodes(SemanticsMatcher("any") { true }).fetchSemanticsNodes().flatMap { it.config.getOrElse(SemanticsProperties.Text) { emptyList() } }
        throw AssertionError("Not on screen: ${what.description}. There: $there")
    }
    /** The choice with this text is the one made. */
    protected fun waitChosen(text: String) = waitFor(hasText(text) and isSelected())
    protected fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)
    /** A number and its name, on one line or one above the other: read as one thing. */
    protected fun shown(vararg texts: String) = waitFor(texts.map { hasText(it) }.reduce { a, b -> a and b })
    protected fun waitGone(text: String) = screen.waitUntil(5_000) { screen.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty() }
    /** [rank] tells apart the same text shown several times. */
    protected fun tap(text: String, rank: Int? = null) { waitFor(text); (if (rank == null) screen.onNodeWithText(text) else screen.onAllNodesWithText(text)[rank]).performClick() }
    /** Taps an icon, or a large button, by the label read aloud. */
    protected fun tapIcon(label: String) {
        screen.waitUntil(5_000) { screen.onAllNodesWithContentDescription(label).fetchSemanticsNodes().isNotEmpty() }
        screen.onNodeWithContentDescription(label).performClick()
    }
    /** The button with this text; [rank] tells apart the one of a dialog, drawn last, from the one behind it. */
    protected fun button(text: String, rank: Int = 0) = screen.onAllNodes(hasText(text) and hasClickAction())[rank]
    /** What is typed in a field. */
    protected fun text(field: String) = screen.onNodeWithContentDescription(field).fetchSemanticsNode().config[SemanticsProperties.EditableText].text
    protected fun nameField() = screen.onNode(hasSetTextAction() and hasText("Name"))
}
