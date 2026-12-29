package io.github.ppgerard.mevsme.gym

/** An exercise and its number of sets, as planned in a workout. */
data class Planned(val exerciseId: Long, val sets: Int)

/** The exercises of a workout in order. A block is one exercise, or several in a superset. */
typealias Plan = List<List<Planned>>

const val DEFAULT_SETS = 3
const val MAX_SETS = 20

// Each change returns a new plan. A position that no longer exists (two quick taps) changes nothing.

fun Plan.added(exerciseIds: List<Long>): Plan = this + exerciseIds.map { listOf(Planned(it, DEFAULT_SETS)) }

fun Plan.moved(from: Int, to: Int): Plan =
    if (from !in indices || to !in indices) this else toMutableList().apply { add(to, removeAt(from)) }

fun Plan.movedInSuperset(block: Int, from: Int, to: Int): Plan = edit(block) { exercises ->
    if (from !in exercises.indices || to !in exercises.indices) exercises else exercises.toMutableList().apply { add(to, removeAt(from)) }
}

/** Joins a block and the next one into one superset. */
fun Plan.joined(block: Int): Plan =
    if (block + 1 !in indices || block < 0) this else take(block) + listOf(this[block] + this[block + 1]) + drop(block + 2)

/** Takes an exercise out of its superset and puts it just after. */
fun Plan.separated(block: Int, place: Int): Plan {
    val exercises = getOrNull(block) ?: return this
    if (exercises.size < 2 || place !in exercises.indices) return this
    return take(block) + listOf(exercises.filterIndexed { i, _ -> i != place }, listOf(exercises[place])) + drop(block + 1)
}

fun Plan.removed(block: Int, place: Int): Plan = edit(block) { it.filterIndexed { i, _ -> i != place } }.filter { it.isNotEmpty() }

fun Plan.setsChanged(block: Int, place: Int, by: Int): Plan = edit(block) { exercises ->
    exercises.mapIndexed { i, it -> if (i == place) it.copy(sets = (it.sets + by).coerceIn(1, MAX_SETS)) else it }
}

private fun Plan.edit(block: Int, change: (List<Planned>) -> List<Planned>): Plan = mapIndexed { i, it -> if (i == block) change(it) else it }

/** "A" for an exercise alone, "A1" and "A2" in a superset. After Z comes AA. */
fun label(block: Int, place: Int, size: Int): String {
    val letter = if (block < 26) "${'A' + block}" else "${'A' + block / 26 - 1}${'A' + block % 26}"
    return if (size == 1) letter else "$letter${place + 1}"
}
