package io.github.ppgerard.mevsme.ui

import android.content.Context
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ppgerard.mevsme.gym.ui.ScreenTest
import io.github.ppgerard.mevsme.watch.FakeWebsite
import java.time.Instant
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

private const val FILES = "https://github.com/ppgerard/fitness-app/releases/download"

@RunWith(AndroidJUnit4::class)
class NewVersionTest : ScreenTest() {
    private var answer = 200 to published("99.0.0")
    private fun published(version: String, file: String = "$FILES/v$version/app.apk") = """{"tag_name":"v$version","assets":[{"browser_download_url":"$FILES/v$version/notes.txt"},{"browser_download_url":"$file"}]}"""
    private val site = FakeWebsite { answer.let { (code, page) -> code to page.toByteArray() } }
    override val releases get() = site.address
    @After fun close() = site.close()

    @Test fun `a new version is told above the tabs, and can wait`() {
        waitFor("Version 99.0.0 is available")
        tap("Download")
        assertEquals("$FILES/v99.0.0/app.apk", shadowOf(screen.activity).nextStartedActivity.dataString)
        tapIcon("Later")
        waitGone("Version 99.0.0 is available")
        leaveAndComeBack()
        tap("Running")
        waitFor("No run yet")
        waitGone("Version 99.0.0 is available")
        assertEquals("Once a day, and nothing about the user", listOf("/repos/ppgerard/fitness-app/releases/latest" to null), site.asked.toList())
        tapIcon("Settings")
        waitFor("Version 99.0.0 is available", part = true)
        button("Download").performScrollTo()
    }

    @Test fun `the message takes the room of no workout`() {
        waitFor("Version 99.0.0 is available")
        tap("Start an empty workout")
        waitFor("Finish")
        tapIcon("Back")
        waitFor("Resume")
        waitGone("Version 99.0.0 is available")
    }

    @Test fun `it asks once a day and remembers the answer`() {
        val store = ApplicationProvider.getApplicationContext<Context>().getSharedPreferences("test", Context.MODE_PRIVATE)
        val start = Instant.parse("2027-01-01T08:00:00Z")
        fun on(day: Long, installed: String = "0.16.0", website: String? = site.address, then: NewVersion.(Instant) -> Unit = {}): Pair<Release?, Boolean> {
            val now = start.plusSeconds(day * 86_400)
            val new = runBlocking { NewVersion(installed, store, this, website).also { it.checkAgain(now) } }
            new.then(now)
            return new.release to new.isShown
        }
        fun asked(what: () -> Unit) = site.asked.size.let { before -> what(); site.asked.size - before }
        screen.waitUntil(5_000) { site.asked.size == 1 } // by the app of the test

        answer = 404 to ""
        assertEquals("Nothing published", null to false, on(0))
        answer = 200 to published("0.16.0")
        assertEquals("Not twice the same day", 0, asked { on(0) })
        assertEquals("The one installed", null to false, on(1))
        answer = 200 to published("0.17.0")
        val new = Release("0.17.0", "$FILES/v0.17.0/app.apk")
        assertEquals(new to true, on(2))
        assertEquals("Put off", new to false, on(2) { later(it) })
        assertEquals(new to false, on(8))
        assertEquals("After a week", new to true, on(9))
        assertEquals("Without a connection", new to true, on(20, website = "http://localhost:1"))
        assertEquals("Installed since", null to false, on(20, installed = "0.17.0"))
        answer = 200 to "<html>"
        assertEquals("An answer that says nothing", new to true, on(30))
        answer = 200 to published("0.18.0", "https://example.org/app.apk")
        assertEquals("A file from elsewhere: the page instead", Release("0.18.0", LAST_VERSION) to true, on(40))
        assertEquals("The apps made to test never ask", 0, asked { assertEquals(null to false, on(50, website = null)) })
    }

    @Test fun `versions are compared number by number`() {
        assertEquals(listOf(true, true, true, false, false, false, false), listOf("0.10.0" to "0.9.1", "1.0" to "0.99.9", "0.16.0.1" to "0.16.0", "0.16.0" to "0.16.0", "0.16" to "0.16.0", "0.15.9" to "0.16.0", "beta" to "0.16.0").map { (new, old) -> isNewer(new, old) })
    }
}
