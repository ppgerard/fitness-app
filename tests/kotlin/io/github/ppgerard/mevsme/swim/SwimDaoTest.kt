package io.github.ppgerard.mevsme.swim

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.gym.Sport
import io.github.ppgerard.mevsme.run.runFile
import io.github.ppgerard.mevsme.run.steady
import io.github.ppgerard.mevsme.watch.Imported
import io.github.ppgerard.mevsme.watch.importActivity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SwimDaoTest {
    private val db = Room.inMemoryDatabaseBuilder<AppDatabase>(ApplicationProvider.getApplicationContext<Context>()).setDriver(AndroidSQLiteDriver()).build()
    private val late = Instant.parse("2027-01-04T23:30:00Z")
    private suspend fun swim(start: Instant, seconds: Double, count: Int = 8) = db.importActivity(swimFile(start, List(count) { seconds }), ZoneOffset.UTC).id

    @After fun close() = db.close()

    @Test fun `a swim is stored once, on the day where it was swum`() = runBlocking {
        val file = swimFile(late, List(40) { 30.0 }, mapOf(20 to 60.0), utcOffset = 3600)
        val first = db.importActivity(file, ZoneOffset.UTC)
        assertEquals(Imported(first.id, Sport.SWIM, true), first)
        assertEquals("The same file again", Imported(first.id, Sport.SWIM, false), db.importActivity(file, ZoneOffset.UTC))
        val past = db.swim().observeSwims().first().single()
        assertEquals(LocalDate.of(2027, 1, 5), past.session.day)
        assertEquals(late.plusSeconds(1260), past.session.endedAt)
        assertEquals(Swim(first.id, 1000.0, 1200, 25.0), past.swim)
        assertEquals("Read again from the stored file", 40, db.lengths(first.id, ZoneOffset.UTC)!!.all.size)
        db.gym().delete(past.session)
        assertEquals(emptyList<Any>(), db.swim().observeSwims().first())
        assertNull("Its file goes with it", db.swim().file(first.id))
    }

    @Test fun `a swim and a run at the same second are two sessions`() = runBlocking {
        db.importActivity(runFile(late, steady(600, 3.0)), ZoneOffset.UTC)
        assertEquals(true, db.importActivity(swimFile(late, List(8) { 30.0 }), ZoneOffset.UTC).isNew)
        assertEquals(2, db.gym().sessionCount())
    }

    @Test fun `the best times are kept for each stroke`() = runBlocking {
        val slow = swim(late, 30.0)
        val fast = swim(late.plusSeconds(86_400), 25.0)
        val breast = swim(late.plusSeconds(2 * 86_400), 35.0, count = 4)
        fun bests() = runBlocking { db.swim().observeBests().first() }.map { listOf(it.stroke, it.best.metres, it.best.seconds, it.best.sessionId) }
        assertEquals(listOf(50 to fast, 100 to fast, 200 to fast), bests().map { it[1] to it[3] })
        db.swim().setStroke(slow, Stroke.FREESTYLE)
        db.swim().setStroke(fast, Stroke.FREESTYLE)
        db.swim().setStroke(breast, Stroke.BREASTSTROKE)
        assertEquals(setOf(listOf(Stroke.FREESTYLE, 50, 50.0, fast), listOf(Stroke.FREESTYLE, 100, 100.0, fast), listOf(Stroke.FREESTYLE, 200, 200.0, fast), listOf(Stroke.BREASTSTROKE, 50, 70.0, breast), listOf(Stroke.BREASTSTROKE, 100, 140.0, breast)), bests().toSet())
        db.swim().setStroke(breast, null)
        assertEquals(setOf(Stroke.FREESTYLE, null), bests().map { it[0] }.toSet())
    }
}
