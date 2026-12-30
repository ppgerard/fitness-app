package io.github.ppgerard.mevsme.gym

import java.io.Serializable

/** An exercise and its number of sets, as planned in a workout. */
data class Planned(val exerciseId: Long, val sets: Int) : Serializable

/** The exercises of a workout in order. A block is one exercise, or several in a superset. */
typealias Plan = List<List<Planned>>

const val DEFAULT_SETS = 3
const val MAX_SETS = 20

// Each change returns a new plan. A position that no longer exists (two quick taps) changes nothing.

fun Plan.added(exerciseIds: List<Long>): Plan = this + exerciseIds.map { listOf(Planned(it, DEFAULT_SETS)) }

fun Plan.moved(from: Int, to: Int): Plan =
    if (from !in indices || to !in indices) this else toMutableList().apply { add(to, removeAt(from)) }

/**
 * Puts the [chosen] exercises together in one block, in their order: a superset. It takes the place of the block of [from], whose exercises
 * that are not chosen come just after it, each alone. Without [from], it takes the place of the first block that holds one of the chosen.
 * Each exercise has its own [T], as it can be there twice.
 */
fun <T> List<List<T>>.grouped(from: T?, chosen: List<T>): List<List<T>> {
    val at = indexOfFirst { block -> if (from != null) from in block else block.any { it in chosen } }
    return flatMapIndexed { i, block ->
        val left = block - chosen.toSet()
        if (i != at) listOf(left) else listOf(chosen) + if (from != null) left.map { listOf(it) } else listOf(left)
    }.filter { it.isNotEmpty() }
}

/** Where an exercise is in a plan. */
data class Place(val block: Int, val place: Int) : Serializable

val Plan.places get() = mapIndexed { b, block -> block.indices.map { Place(b, it) } }

fun Plan.grouped(from: Place?, chosen: List<Place>): Plan = places.grouped(from, chosen).map { block -> block.map { this[it.block][it.place] } }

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
