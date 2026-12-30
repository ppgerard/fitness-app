package io.github.ppgerard.mevsme.watch

import io.github.ppgerard.mevsme.run.readRun
import io.github.ppgerard.mevsme.run.zoneStarts
import io.github.ppgerard.mevsme.run.zones
import io.github.ppgerard.mevsme.swim.Lengths
import io.github.ppgerard.mevsme.swim.SWIM_DISTANCES
import io.github.ppgerard.mevsme.swim.readSwim
import java.io.File
import java.time.ZoneOffset
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Reads the real files of private/fit, when there are some: they never go in the repo. The report tells what was read. */
class RealFilesTest {
    @Test fun `each real file is read, and its parts add up`() {
        val files = File("private/fit").listFiles { it -> it.extension == "fit" }.orEmpty().sorted()
        assumeTrue(files.isNotEmpty())
        val report = files.map { file ->
            val activity = try { readActivity(file.readBytes()) } catch (refused: UnreadableFile) { return@map "${file.name}: refused, ${refused.message}" }
            if (activity.sport == SWIMMING) return@map "${file.name}: " + try { swim(file.name, readSwim(activity, ZoneOffset.UTC)) } catch (refused: UnreadableFile) { "refused, ${refused.message}" }
            if (activity.sport != RUNNING) return@map "${file.name}: another sport"
            val run = readRun(activity, ZoneOffset.UTC)
            val name = file.name
            assertTrue(name, run.points.zipWithNext().all { (a, b) -> b.second > a.second && b.metres >= a.metres })
            listOf(run.kilometres(), run.laps()).filter { it.isNotEmpty() }.forEach { parts ->
                assertEquals(name, run.points.last().metres, parts.sumOf { it.metres }, 11.0)
                assertTrue(name, abs(run.moving - parts.sumOf { it.seconds }) <= maxOf(3.0, 0.011 * run.moving))
            }
            val bests = listOf(400, 1000, 5000, 10000).map { run.best(it.toDouble()) }
            assertTrue(name, bests.filterNotNull().zipWithNext().all { (a, b) -> a < b })
            val zones = run.zones?.let { zones(run.hearts(), zoneStarts(it)) }
            // The watch also tells the time in zone 1, in milliseconds.
            if (zones != null) assertEquals(name, activity.session.scaled(65, 1000.0)!!, zones.first(), 5.0)
            "$name: ${run.start} ${run.metres.toInt()} m, ${run.moving} s of ${run.seconds}, heart ${run.heart}/${run.maxHeart}, ascent ${run.ascent}, cadence ${run.cadence}, laps ${run.laps().size}, curve from ${run.moments().firstOrNull()?.pace?.toInt()} s/km, fastest ${run.moments().minOfOrNull { it.pace }?.toInt()}, best $bests, 6 min ${run.farthest(360)?.toInt()}, zones ${run.zones} ${zones?.map { it.toInt() }}"
        }
        println(report.joinToString("\n"))
    }

    private fun swim(name: String, swim: Lengths): String {
        val sets = swim.sets()
        assertEquals(name, swim.metres, sets.sumOf { it.metres }, 0.1)
        assertEquals(name, swim.seconds.toDouble(), sets.sumOf { it.seconds + (it.rest ?: 0.0) }, swim.all.size * 1.0) // the start of a length is told to the second
        val bests = SWIM_DISTANCES.map { swim.best(it) }
        assertTrue(name, bests.filterNotNull().zipWithNext().all { (a, b) -> a < b })
        return "${swim.start} ${swim.metres.toInt()} m, ${swim.moving} s of ${swim.seconds}, pool ${swim.pool}, sets ${sets.map { "${it.metres.toInt()} m in ${it.seconds.toInt()} s, ${it.rest?.toInt()}" }}, best $bests"
    }
}
