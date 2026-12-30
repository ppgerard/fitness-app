package io.github.ppgerard.mevsme.watch

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Writes FIT files for the tests: invented activities, in the form of a watch. */
class FitWriter(private val order: ByteOrder = ByteOrder.LITTLE_ENDIAN) {
    private val out = ByteArrayOutputStream()

    /** A field: its number, the size of its type and the type. */
    enum class Type(val code: Int, val size: Int) { ENUM(0x00, 1), UINT8(0x02, 1), UINT16(0x84, 2), SINT32(0x85, 4), UINT32(0x86, 4) }

    private fun number(value: Long, size: Int) = ByteBuffer.allocate(8).order(order).let { if (order == ByteOrder.LITTLE_ENDIAN) it.putLong(value).array().copyOf(size) else it.putLong(value).array().copyOfRange(8 - size, 8) }

    /** A message, with its definition before it. A null value is written as the format says: "no value". */
    fun message(kind: Int, vararg fields: Triple<Int, Type, Number?>, local: Int = 0, developer: Int = 0, addedNumber: Int = 0, addedBytes: ByteArray = ByteArray(developer) { 0x55 }) = apply {
        out.write(0x40 or local or if (developer > 0) 0x20 else 0)
        out.write(0)
        out.write(if (order == ByteOrder.BIG_ENDIAN) 1 else 0)
        out.write(number(kind.toLong(), 2))
        out.write(fields.size)
        fields.forEach { (number, type, _) -> out.write(number); out.write(type.size); out.write(type.code) }
        if (developer > 0) { out.write(1); out.write(addedNumber); out.write(developer); out.write(0) }
        out.write(local)
        data(*fields)
        out.write(addedBytes)
    }

    private fun data(vararg fields: Triple<Int, Type, Number?>) = fields.forEach { (_, type, value) ->
        out.write(number(value?.toLong() ?: if (type == Type.SINT32) 0x7fffffffL else -1L, type.size))
    }

    /** Says what the field [number] added to the format holds: numbers with a point, under a [name]. */
    fun describe(number: Int, name: String) = apply {
        val text = name.toByteArray() + 0
        out.write(0x40); out.write(0); out.write(if (order == ByteOrder.BIG_ENDIAN) 1 else 0); out.write(number(206, 2))
        out.write(4)
        listOf(Triple(0, 1, 2), Triple(1, 1, 2), Triple(2, 1, 2), Triple(3, text.size, 7)).forEach { (field, size, type) -> out.write(field); out.write(size); out.write(type) }
        out.write(0); out.write(0); out.write(number); out.write(0x88); out.write(text)
    }

    /** A message that also holds the [values] of an added field. */
    fun message(kind: Int, vararg fields: Triple<Int, Type, Number?>, added: Int, values: List<Float>) = apply {
        message(kind, *fields, developer = 4 * values.size, addedNumber = added, addedBytes = values.flatMap { number(it.toRawBits().toLong() and 0xffffffffL, 4).toList() }.toByteArray())
    }

    /** The same kind of message as the last one at this place, with the short form of the time. */
    fun compressed(local: Int, time: Long, vararg fields: Triple<Int, Type, Number?>) = apply { out.write(0x80 or (local shl 5) or (time and 0x1f).toInt()); data(*fields) }

    fun bytes(): ByteArray {
        val data = out.toByteArray()
        val header = ByteBuffer.allocate(14).order(ByteOrder.LITTLE_ENDIAN).put(14).put(0x20).putShort(2100).putInt(data.size).put(".FIT".toByteArray()).putShort(0).array()
        val all = header + data
        val crc = crc(all, 0, all.size)
        return all + byteArrayOf(crc.toByte(), (crc shr 8).toByte())
    }
}
