package io.github.ppgerard.mevsme.run

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.gym.Sport
import io.github.ppgerard.mevsme.watch.Imported
import io.github.ppgerard.mevsme.watch.UnreadableFile
import io.github.ppgerard.mevsme.watch.importActivity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RunDaoTest {
    private val db = Room.inMemoryDatabaseBuilder<AppDatabase>(ApplicationProvider.getApplicationContext<Context>()).setDriver(AndroidSQLiteDriver()).build()
    private val late = Instant.parse("2027-01-04T23:30:00Z")

    @After fun close() = db.close()

    @Test fun `a run is stored once, on the day where it was run`() = runBlocking {
        val file = runFile(late, steady(1800, 3.0, heart = 155), utcOffset = 3600)
        val first = db.importActivity(file, ZoneId.of("America/New_York"))
        assertEquals(true, first.isNew)
        assertEquals("The same file again", Imported(first.id, Sport.RUN, false), db.importActivity(file, ZoneOffset.UTC))
        val past = db.run().observeRuns().first().single()
        assertEquals(LocalDate.of(2027, 1, 5), past.session.day)
        assertEquals(Sport.RUN, past.session.sport)
        assertEquals(late.plusSeconds(1800), past.session.endedAt)
        assertEquals(Run(first.id, 5400.0, 1800, 155, 155, sixMinutes = 1080.0, outline = "", zones = ""), past.run)
        val track = db.track(first.id, ZoneOffset.UTC)!!
        assertEquals("Read again from the stored file", listOf(1801, 6), listOf(track.points.size, track.kilometres().size))

        db.gym().delete(past.session)
        assertEquals(emptyList<Any>(), db.run().observeRuns().first())
        assertNull("Its file goes with it", db.run().file(first.id))
    }

    @Test fun `a file of another sport stores nothing`() = runBlocking {
        assertEquals("it is neither a run nor a swim", (runCatching { db.importActivity(runFile(late, steady(100, 2.0), sport = 2), ZoneOffset.UTC) }.exceptionOrNull() as UnreadableFile).message)
        assertEquals(0, db.gym().sessionCount())
    }

    @Test fun `an open workout stays the open one when a run comes in`() = runBlocking {
        val workout = db.gym().startSession(null, late, ZoneOffset.UTC)
        db.importActivity(runFile(late.plusSeconds(60), steady(600, 3.0)), ZoneOffset.UTC)
        assertEquals(workout, db.gym().openSession()!!.id)
    }
}
