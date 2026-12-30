package io.github.ppgerard.mevsme.gym

import org.junit.Assert.assertEquals
import org.junit.Test

class PlanTest {
    private fun one(id: Long, sets: Int = 3) = listOf(Planned(id, sets))
    private val plan: Plan = listOf(one(1), one(2, 2), one(3))

    @Test fun `exercises are joined in a superset and separated again`() {
        val superset = plan.joined(0)
        assertEquals(listOf(one(1) + one(2, 2), one(3)), superset)
        assertEquals("Three exercises", listOf(one(1) + one(2, 2) + one(3)), superset.joined(0))
        assertEquals("The last block has no next one", superset, superset.joined(1))
        assertEquals(listOf(one(2, 2), one(1), one(3)), superset.separated(0, 0))
        assertEquals(plan, superset.separated(0, 1))
        assertEquals("An exercise alone stays", plan, plan.separated(0, 0))
        val twice: Plan = listOf(one(1) + one(1))
        assertEquals("The same exercise twice", listOf(one(1), one(1)), twice.separated(0, 0))
    }

    @Test fun `exercises are added, moved and removed`() {
        assertEquals(plan + listOf(one(7), one(8)), plan.added(listOf(7, 8)))
        assertEquals(listOf(one(3), one(1), one(2, 2)), plan.moved(2, 0))
        assertEquals(listOf(one(2, 2), one(3), one(1)), plan.moved(0, 2))
        assertEquals(listOf(one(2, 2) + one(1), one(3)), plan.joined(0).movedInSuperset(0, 0, 1))
        assertEquals("No empty block is left", listOf(one(1), one(3)), plan.removed(1, 0))
        assertEquals(listOf(one(2, 2), one(3)), plan.joined(0).removed(0, 0))
    }

    @Test fun `sets stay between 1 and the maximum, and unknown positions change nothing`() {
        assertEquals(4, plan.setsChanged(0, 0, +1)[0][0].sets)
        assertEquals(1, plan.setsChanged(0, 0, -9)[0][0].sets)
        assertEquals(MAX_SETS, plan.setsChanged(0, 0, +99)[0][0].sets)
        listOf(plan.moved(0, 3), plan.moved(-1, 0), plan.joined(-1), plan.joined(5), plan.separated(5, 0), plan.removed(5, 0), plan.removed(0, 5), plan.setsChanged(5, 0, 1), plan.movedInSuperset(0, 0, 1))
            .forEach { assertEquals(plan, it) }
    }

    @Test fun `labels name the superset`() {
        assertEquals(listOf("A", "B1", "B2", "Z", "AA", "AB2"), listOf(label(0, 0, 1), label(1, 0, 2), label(1, 1, 2), label(25, 0, 1), label(26, 0, 1), label(27, 1, 2)))
    }
}
