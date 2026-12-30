package io.github.ppgerard.mevsme.body

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ppgerard.mevsme.data.AppDatabase
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PainTest {
    private val db = Room.inMemoryDatabaseBuilder<AppDatabase>(ApplicationProvider.getApplicationContext<Context>()).setDriver(AndroidSQLiteDriver()).build()
    private val gym = db.gym()
    private val body = db.body()
    private val monday = Instant.parse("2027-01-04T17:00:00Z")
    private val day = monday.atZone(ZoneOffset.UTC).toLocalDate()

    @After fun close() = db.close()

    private suspend fun session(days: Long, finished: Boolean = true): Long {
        val at = monday + Duration.ofDays(days)
        return gym.startSession(null, at, ZoneOffset.UTC).also { if (finished) gym.finish(it, at + Duration.ofHours(1)) }
    }
    private suspend fun asked(session: Long) = body.observeQuestions(session).first().map { it.pain.name to it.cameBack }

    @Test fun `a pain is asked about after each later session, until it is resolved`() = runBlocking {
        val before = session(-2)
        val first = session(0)
        body.save(Pain(part = BodyPart.SHOULDER, side = Side.LEFT, start = day, origin = "Upper", sessionId = first, notedAt = monday + Duration.ofMinutes(20)))
        val second = session(2); val third = session(4)
        assertEquals("Neither the session it comes from nor the one before", listOf(emptyList<Any>(), emptyList()), listOf(asked(before), asked(first)))
        assertEquals(listOf("Left shoulder" to null), asked(second))

        val pain = body.observePains().first().single()
        body.save(PainAnswer(pain.id, second, true))
        body.save(PainAnswer(pain.id, second, false)) // corrected
        body.save(PainAnswer(pain.id, second, true))
        assertEquals(listOf("Left shoulder" to true), asked(second))
        body.resolve(body.observeQuestions(third).first().single(), day.plusDays(4))
        assertEquals("Resolved: it did not come back", listOf("Left shoulder" to false), asked(third))
        assertEquals(emptyList<Any>(), asked(session(6)))
        assertEquals("What was answered stays", listOf(true, false), body.observeAnswers().first().map { it.cameBack })

        body.resolve(pain.id, null)
        val fifth = session(8, finished = false)
        assertEquals("Not during the session", emptyList<Any>(), asked(fifth))
        gym.finish(fifth, monday + Duration.ofDays(9))
        assertEquals("Not over after all: asked again", listOf("Left shoulder" to null), asked(fifth))
    }

    @Test fun `a pain outlives the workout it comes from`() = runBlocking {
        val first = session(0); val second = session(2)
        body.save(Pain(part = BodyPart.KNEE, side = Side.BOTH, start = day, origin = "Legs", sessionId = first, notedAt = monday))
        val pain = body.observePains().first().single()
        assertEquals("Knee, both sides", pain.name)
        body.save(PainAnswer(pain.id, second, true))
        listOf(first, second).forEach { gym.delete(gym.session(it)!!) }
        val left = body.observePains().first().single()
        assertEquals("Legs", left.origin)
        assertNull(left.sessionId)
        assertEquals(emptyList<Any>(), body.observeAnswers().first())
        body.delete(left)
        assertEquals(emptyList<Any>(), body.observePains().first())
    }
}
