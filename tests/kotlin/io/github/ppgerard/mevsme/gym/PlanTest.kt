package io.github.ppgerard.mevsme.gym

import org.junit.Assert.assertEquals
import org.junit.Test

class PlanTest {
    private fun one(id: Long, sets: Int = 3) = listOf(Planned(id, sets))
    private val plan: Plan = listOf(one(1), one(2, 2), one(3))

    @Test fun `a superset is made of any exercises, changed and split`() {
        fun at(vararg blocks: Int) = blocks.map { Place(it, 0) }
        assertEquals("Not only the next one, at the place of the first", listOf(one(1) + one(3), one(2, 2)), plan.grouped(null, at(0, 2)))
        assertEquals("In the order they are chosen", listOf(one(3) + one(1), one(2, 2)), plan.grouped(null, at(2, 0)))
        assertEquals("At the place of the exercise it starts from", listOf(one(1), one(3) + one(2, 2)), plan.grouped(Place(2, 0), at(2, 1)))

        val superset = plan.grouped(null, at(0, 1))
        assertEquals(listOf(one(1) + one(2, 2), one(3)), superset)
        val (first, second) = superset.places[0]
        assertEquals("Another order", listOf(one(2, 2) + one(1), one(3)), superset.grouped(first, listOf(second, first)))
        assertEquals("A third exercise", listOf(one(1) + one(2, 2) + one(3)), superset.grouped(first, listOf(first, second, Place(1, 0))))
        assertEquals("One is taken out for another", listOf(one(1) + one(3), one(2, 2)), superset.grouped(first, listOf(first, Place(1, 0))))
        assertEquals("Split", plan, superset.grouped(first, emptyList()))
        assertEquals("One taken from another superset", listOf(one(1), one(3) + one(2, 2)), superset.grouped(Place(1, 0), listOf(Place(1, 0), second)))

        val twice: Plan = listOf(one(1), one(2), one(1))
        assertEquals("The same exercise twice", listOf(one(1), one(2) + one(1)), twice.grouped(null, at(1, 2)))
    }

    @Test fun `exercises are added, moved and removed`() {
        assertEquals(plan + listOf(one(7), one(8)), plan.added(listOf(7, 8)))
        assertEquals(listOf(one(3), one(1), one(2, 2)), plan.moved(2, 0))
        assertEquals(listOf(one(2, 2), one(3), one(1)), plan.moved(0, 2))
        assertEquals("No empty block is left", listOf(one(1), one(3)), plan.removed(1, 0))
        assertEquals(listOf(one(2, 2), one(3)), listOf(one(1) + one(2, 2), one(3)).removed(0, 0))
    }

    @Test fun `sets stay between 1 and the maximum, and unknown positions change nothing`() {
        assertEquals(4, plan.setsChanged(0, 0, +1)[0][0].sets)
        assertEquals(1, plan.setsChanged(0, 0, -9)[0][0].sets)
        assertEquals(MAX_SETS, plan.setsChanged(0, 0, +99)[0][0].sets)
        listOf(plan.moved(0, 3), plan.moved(-1, 0), plan.removed(5, 0), plan.removed(0, 5), plan.setsChanged(5, 0, 1))
            .forEach { assertEquals(plan, it) }
    }

    @Test fun `labels name the superset`() {
        assertEquals(listOf("A", "B1", "B2", "Z", "AA", "AB2"), listOf(label(0, 0, 1), label(1, 0, 2), label(1, 1, 2), label(25, 0, 1), label(26, 0, 1), label(27, 1, 2)))
    }
}
