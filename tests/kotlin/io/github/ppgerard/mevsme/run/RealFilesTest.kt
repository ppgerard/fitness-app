package io.github.ppgerard.mevsme.run

import io.github.ppgerard.mevsme.watch.RUNNING
import io.github.ppgerard.mevsme.watch.UnreadableFile
import io.github.ppgerard.mevsme.watch.readActivity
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
            if (activity.sport != RUNNING) return@map "${file.name}: not a run"
            val run = readRun(activity, ZoneOffset.UTC)
            val name = file.name
            assertTrue(name, run.points.zipWithNext().all { (a, b) -> b.second > a.second && b.metres >= a.metres })
            listOf(run.kilometres(), run.laps()).filter { it.isNotEmpty() }.forEach { parts ->
                assertEquals(name, run.points.last().metres, parts.sumOf { it.metres }, 11.0)
                assertTrue(name, abs(run.moving - parts.sumOf { it.seconds }) <= maxOf(3.0, 0.011 * run.moving))
            }
            val bests = listOf(400, 1000, 5000, 10000).map { run.best(it.toDouble()) }
            assertTrue(name, bests.filterNotNull().zipWithNext().all { (a, b) -> a < b })
            "$name: ${run.start} ${run.metres.toInt()} m, ${run.moving} s of ${run.seconds}, heart ${run.heart}/${run.maxHeart}, ascent ${run.ascent}, cadence ${run.cadence}, laps ${run.laps().size}, best $bests, 6 min ${run.farthest(360)?.toInt()}"
        }
        println(report.joinToString("\n"))
    }
}
