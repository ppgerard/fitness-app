package io.github.ppgerard.mevsme.gym

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.data.fillIfNew
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExerciseLibraryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val library = parseLibrary(context.assets.open("exercises.txt").bufferedReader().use { it.readText() })

    @Test fun `every exercise of the library is usable`() {
        assertTrue("The library was read", library.size >= 60)
        assertEquals("No name twice", library.size, library.map { it.exercise.name.lowercase() }.toSet().size)
        library.forEach {
            assertTrue("${it.exercise.name} has a primary muscle", it.primary.isNotEmpty())
            assertTrue("${it.exercise.name}: a muscle is primary or secondary", (it.primary intersect it.secondary).isEmpty())
        }
        val bench = library.first { it.exercise.name == "Flat Barbell Bench Press" }
        assertEquals(setOf(Muscle.CHEST) to setOf(Muscle.FRONT_DELTS, Muscle.TRICEPS), bench.primary to bench.secondary)
    }

    @Test fun `the library is loaded once, and what is deleted stays deleted`() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder<AppDatabase>(context).setDriver(AndroidSQLiteDriver()).build()
        db.fillIfNew { library }
        val gym = db.gym()
        assertEquals(library.map { it.exercise.name }.toSet(), gym.exercises().map { it.name }.toSet())

        gym.delete(gym.exerciseNamed("plank")!!)
        db.fillIfNew { error("The library must not be read again") }
        assertEquals(library.size - 1, gym.exercises().size)
        db.close()
    }
}
