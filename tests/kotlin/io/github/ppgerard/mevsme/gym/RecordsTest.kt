package io.github.ppgerard.mevsme.gym

import io.github.ppgerard.mevsme.data.WeightUnit
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class RecordsTest {
    private val start = Instant.parse("2027-01-04T17:00:00Z")
    private fun set(weight: Double?, reps: Int, unit: WeightUnit = WeightUnit.KG) = LoggedSet(1, 1, weight, unit.takeIf { weight != null }, reps = reps, loggedAt = start)
    private fun held(seconds: Int, weight: Double? = null) = LoggedSet(1, 1, weight, WeightUnit.KG.takeIf { weight != null }, seconds = seconds, loggedAt = start)

    @Test fun `a record is more weight or more reps than any set before`() {
        val before = listOf(set(60.0, 8), set(70.0, 3))
        fun check(vararg done: LoggedSet) = records(done.toList(), before).map { it.weight to it.reps }
        assertEquals("Heavier", listOf(72.5 to 1), check(set(72.5, 1)))
        assertEquals("More reps", listOf(60.0 to 9), check(set(60.0, 9)))
        assertEquals("Never 5 reps with as much", listOf(65.0 to 5), check(set(65.0, 5)))
        assertEquals("Lighter and shorter, or the same", emptyList<Any>(), check(set(60.0, 8), set(55.0, 8), set(70.0, 2)))
        assertEquals("One record hides the smaller ones, and is told once", listOf(65.0 to 9), check(set(60.0, 9), set(65.0, 9), set(65.0, 9)))
        assertEquals("The first time beats nothing", emptyList<LoggedSet>(), records(listOf(set(60.0, 8)), emptyList()))
    }

    @Test fun `units, bodyweight and time compare too`() {
        assertEquals("100 kg is 220.46 lb", emptyList<LoggedSet>(), records(listOf(set(220.46, 5, WeightUnit.LB)), listOf(set(100.0, 5))))
        assertEquals(1, records(listOf(set(225.0, 5, WeightUnit.LB)), listOf(set(100.0, 5))).size)
        assertEquals("Without help, then with an added weight", 1, records(listOf(set(null, 8), set(10.0, 8)), listOf(set(-20.0, 8))).size)
        assertEquals("More help is not a record", 0, records(listOf(set(-30.0, 8)), listOf(set(-20.0, 8))).size)
        assertEquals(listOf(65), records(listOf(held(60), held(65)), listOf(held(60))).map { it.seconds })
    }

    @Test fun `the best sets are the heaviest for each number of reps`() {
        val sets = listOf(set(60.0, 8), set(70.0, 3), set(55.0, 8), set(60.0, 5), set(50.0, 12), set(70.0, 3))
        assertEquals(listOf(70.0 to 3, 60.0 to 8, 50.0 to 12), bests(sets).map { it.weight to it.reps })
    }

    @Test fun `the 1RM is estimated with the reps left, up to 10 reps`() {
        assertEquals(80.0, set(60.0, 10).oneRepMax()!!, 1e-9) // 60 x (1 + 10 / 30)
        assertEquals("8 done and 2 left are 10", 80.0, set(60.0, 8).copy(rir = 2).oneRepMax()!!, 1e-9)
        assertEquals("A single one is measured, not estimated", 100.0, set(100.0, 1).oneRepMax()!!, 1e-9)
        listOf(set(60.0, 11), set(60.0, 9).copy(rir = 2), set(null, 8), set(-20.0, 8), held(30, 20.0)).forEach { assertEquals("$it", null, it.oneRepMax()) }
        assertEquals(100.0, convert(convert(100.0, WeightUnit.KG, WeightUnit.LB), WeightUnit.LB, WeightUnit.KG), 1e-9)
    }

    @Test fun `a session left open ended with its last set`() {
        val session = Session(1, null, "Upper", LocalDate.of(2027, 1, 4), start)
        val last = start + Duration.ofMinutes(70)
        val sets = listOf(set(60.0, 8), set(60.0, 8).copy(loggedAt = last))
        val later = start + Duration.ofMinutes(80)
        assertEquals(later, session.end(sets, later))
        assertEquals(last, session.end(sets, start + Duration.ofHours(14)))
        assertEquals("Without any set", start + Duration.ofHours(14), session.end(emptyList(), start + Duration.ofHours(14)))
    }
}
