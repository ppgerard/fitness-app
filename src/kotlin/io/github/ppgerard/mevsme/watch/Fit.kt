package io.github.ppgerard.mevsme.watch

import io.github.ppgerard.mevsme.tr
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Why a file cannot be read, in words for the user. */
class UnreadableFile(message: String) : Exception(message)

/** One message of a FIT file: its [kind] and its numbers, by field. A field without a value is absent. [added] are the fields outside the format, by name. */
class FitMessage(val kind: Int, private val fields: Map<Int, Double>, private val added: Map<String, List<Double>> = emptyMap()) {
    operator fun get(field: Int): Double? = fields[field]
    /** A field stored as a whole number: value = stored / [scale] - [offset]. */
    /** The values of a field that the maker of the watch added to the format. */
    fun added(name: String): List<Double>? = added[name]
    fun scaled(field: Int, scale: Double, offset: Double = 0.0): Double? = fields[field]?.let { it / scale - offset }
}

/** The number of the time of a message, in seconds since [FIT_EPOCH]. */
const val TIME = 253
/** 31 December 1989, 00:00 UTC, in seconds since 1970. */
const val FIT_EPOCH = 631_065_600L

private class Field(val number: Int, val size: Int, val type: Int)
/** For a field [added] to the format, [Field.type] is the number of who added it: its true type and its name are told by a message of the kind [DESCRIPTION]. */
private class Definition(val kind: Int, val order: ByteOrder, val fields: List<Field>, val added: List<Field>)
private class Added(val name: String, val type: Int)
private const val DESCRIPTION = 206
private const val TEXT = 7

/** Size of a value and what stands for "no value", by type. Texts and unknown types are skipped. */
private fun ByteBuffer.value(type: Int): Double? = when (type and 0x1f) {
    0, 2, 13 -> (get().toInt() and 0xff).takeIf { it != 0xff }?.toDouble()
    1 -> get().takeIf { it != Byte.MAX_VALUE }?.toDouble()
    3 -> short.takeIf { it != Short.MAX_VALUE }?.toDouble()
    4 -> (short.toInt() and 0xffff).takeIf { it != 0xffff }?.toDouble()
    5 -> int.takeIf { it != Int.MAX_VALUE }?.toDouble()
    6 -> (int.toLong() and 0xffffffffL).takeIf { it != 0xffffffffL }?.toDouble()
    8 -> float.takeIf { !it.isNaN() }?.toDouble()
    9 -> double.takeIf { !it.isNaN() }
    10 -> (get().toInt() and 0xff).takeIf { it != 0 }?.toDouble()
    11 -> (short.toInt() and 0xffff).takeIf { it != 0 }?.toDouble()
    12 -> (int.toLong() and 0xffffffffL).takeIf { it != 0L }?.toDouble()
    else -> null
}

private fun size(type: Int) = when (type and 0x1f) { 0, 1, 2, 10, 13 -> 1; 3, 4, 11 -> 2; 5, 6, 8, 12 -> 4; 9 -> 8; else -> 0 }

/**
 * Reads the messages of a FIT file (Garmin's format, used by Suunto too): https://developer.garmin.com/fit/protocol/.
 * Of a list of values, only the first one is kept, except in the fields added to the format.
 */
fun readFit(bytes: ByteArray): List<FitMessage> {
    val buffer = ByteBuffer.wrap(bytes)
    val messages = mutableListOf<FitMessage>()
    try {
        do readPart(buffer, messages) while (buffer.remaining() > 14) // several files can follow each other in one
    } catch (_: RuntimeException) { // it says that more follows than there is
        throw UnreadableFile(tr("the file is damaged", "le fichier est abîmé"))
    }
    return messages
}

private fun readPart(buffer: ByteBuffer, messages: MutableList<FitMessage>) {
    if (buffer.remaining() < 14) throw UnreadableFile(tr("the file is cut", "le fichier est incomplet"))
    val start = buffer.position()
    buffer.order(ByteOrder.LITTLE_ENDIAN)
    val header = buffer.get().toInt() and 0xff
    buffer.position(start + 4)
    val length = buffer.int
    val mark = ByteArray(4).also { buffer.get(it) }
    if (String(mark, Charsets.US_ASCII) != ".FIT") throw UnreadableFile(tr("it is not a FIT file", "ce n'est pas un fichier FIT"))
    val end = start + header + length
    if (length <= 0 || end + 2 > buffer.limit()) throw UnreadableFile(tr("the file is cut", "le fichier est incomplet"))
    if (crc(buffer.array(), start, end) != (buffer.getShort(end).toInt() and 0xffff)) throw UnreadableFile(tr("the file is damaged", "le fichier est abîmé"))
    buffer.position(start + header)

    val definitions = arrayOfNulls<Definition>(16)
    val known = HashMap<Pair<Int, Int>, Added>()
    var time = 0L
    while (buffer.position() < end) {
        val head = buffer.get().toInt() and 0xff
        val compressed = head and 0x80 != 0
        val local = if (compressed) head shr 5 and 0x3 else head and 0xf
        if (!compressed && head and 0x40 != 0) {
            definitions[local] = readDefinition(buffer, developer = head and 0x20 != 0)
            continue
        }
        val definition = definitions[local] ?: throw UnreadableFile(tr("the file is damaged", "le fichier est abîmé"))
        val fields = HashMap<Int, Double>()
        var name = ""
        buffer.order(definition.order)
        definition.fields.forEach { field ->
            val next = buffer.position() + field.size
            val size = size(field.type)
            if (size > 0 && field.size % size == 0) buffer.value(field.type)?.let { fields[field.number] = it }
            if (definition.kind == DESCRIPTION && field.number == 3 && field.type and 0x1f == TEXT) name = String(buffer.array(), next - field.size, field.size, Charsets.UTF_8).substringBefore('\u0000')
            buffer.position(next)
        }
        val added = HashMap<String, List<Double>>()
        definition.added.forEach { field ->
            val next = buffer.position() + field.size
            known[field.type to field.number]?.let { own ->
                val size = size(own.type)
                if (size > 0 && field.size % size == 0) added[own.name] = List(field.size / size) { buffer.value(own.type) }.filterNotNull()
            }
            buffer.position(next)
        }
        if (definition.kind == DESCRIPTION) fields[2]?.let { type -> known[(fields[0]?.toInt() ?: 0) to (fields[1]?.toInt() ?: 0)] = Added(name, type.toInt()) }
        // The short form of the time: its 5 last bits, which go round.
        if (compressed) fields[TIME] = (time + ((head and 0x1f) - time and 0x1f)).toDouble()
        fields[TIME]?.let { time = it.toLong() }
        messages += FitMessage(definition.kind, fields, added)
    }
    buffer.position(end + 2)
}

private fun readDefinition(buffer: ByteBuffer, developer: Boolean): Definition {
    buffer.get()
    val order = if (buffer.get().toInt() == 1) ByteOrder.BIG_ENDIAN else ByteOrder.LITTLE_ENDIAN
    val kind = buffer.order(order).short.toInt() and 0xffff
    fun byte() = buffer.get().toInt() and 0xff
    val fields = List(byte()) { Field(byte(), byte(), byte()) }
    return Definition(kind, order, fields, if (developer) List(byte()) { Field(byte(), byte(), byte()) } else emptyList())
}

private val CRC = intArrayOf(0x0000, 0xCC01, 0xD801, 0x1400, 0xF001, 0x3C00, 0x2800, 0xE401, 0xA001, 0x6C00, 0x7800, 0xB401, 0x5000, 0x9C01, 0x8801, 0x4400)

/** The check number of the format, on the bytes from [from] to [to]. */
fun crc(bytes: ByteArray, from: Int, to: Int): Int {
    var crc = 0
    for (i in from until to) {
        val byte = bytes[i].toInt()
        crc = (crc shr 4) xor CRC[crc and 0xf] xor CRC[byte and 0xf]
        crc = (crc shr 4) xor CRC[crc and 0xf] xor CRC[byte shr 4 and 0xf]
    }
    return crc
}
