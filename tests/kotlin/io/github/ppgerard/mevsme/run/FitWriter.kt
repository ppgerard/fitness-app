package io.github.ppgerard.mevsme.run

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.time.Instant

/** Writes FIT files for the tests: invented runs, in the form of a watch. */
class FitWriter(private val order: ByteOrder = ByteOrder.LITTLE_ENDIAN) {
    private val out = ByteArrayOutputStream()

    /** A field: its number, the size of its type and the type. */
    enum class Type(val code: Int, val size: Int) { ENUM(0x00, 1), UINT8(0x02, 1), UINT16(0x84, 2), SINT32(0x85, 4), UINT32(0x86, 4) }

    private fun number(value: Long, size: Int) = ByteBuffer.allocate(8).order(order).let { if (order == ByteOrder.LITTLE_ENDIAN) it.putLong(value).array().copyOf(size) else it.putLong(value).array().copyOfRange(8 - size, 8) }

    /** A message, with its definition before it. A null value is written as the format says: "no value". */
    fun message(kind: Int, vararg fields: Triple<Int, Type, Number?>, local: Int = 0, developer: Int = 0) = apply {
        out.write(0x40 or local or if (developer > 0) 0x20 else 0)
        out.write(0)
        out.write(if (order == ByteOrder.BIG_ENDIAN) 1 else 0)
        out.write(number(kind.toLong(), 2))
        out.write(fields.size)
        fields.forEach { (number, type, _) -> out.write(number); out.write(type.size); out.write(type.code) }
        if (developer > 0) { out.write(1); out.write(0); out.write(developer); out.write(0) }
        out.write(local)
        data(*fields)
        repeat(developer) { out.write(0x55) }
    }

    private fun data(vararg fields: Triple<Int, Type, Number?>) = fields.forEach { (_, type, value) ->
        out.write(number(value?.toLong() ?: if (type == Type.SINT32) 0x7fffffffL else -1L, type.size))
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

/** What the watch writes at a second: null when it has nothing. [cadence] is counted on one leg. */
class Sample(val second: Int, val metres: Double? = null, val heart: Int? = null, val altitude: Double? = null, val lat: Double? = null, val lon: Double? = null, val cadence: Double? = null)

/** A run as a file. [stops] are pauses told by the watch; [laps] are the seconds where a lap ends; [kind] 3 is a trail. */
fun runFile(
    start: Instant, samples: List<Sample>, laps: List<Int> = emptyList(), stops: List<IntRange> = emptyList(), sport: Int = 1,
    totalMetres: Double? = null, totalSeconds: Double? = null, heart: Int? = null, ascent: Int? = null, utcOffset: Int? = 0, kind: Int? = null,
): ByteArray {
    val begin = start.epochSecond - FIT_EPOCH
    val end = begin + samples.last().second
    fun semicircles(degrees: Double?) = degrees?.let { (it / 180 * (1L shl 31)).toLong() }
    return FitWriter().apply {
        message(0, Triple(0, FitWriter.Type.ENUM, 4), Triple(1, FitWriter.Type.UINT16, 23))
        samples.forEach {
            message(
                20, Triple(TIME, FitWriter.Type.UINT32, begin + it.second), Triple(5, FitWriter.Type.UINT32, it.metres?.let { m -> Math.round(m * 100) }), Triple(3, FitWriter.Type.UINT8, it.heart),
                Triple(2, FitWriter.Type.UINT16, it.altitude?.let { a -> Math.round((a + 500) * 5) }), Triple(0, FitWriter.Type.SINT32, semicircles(it.lat)), Triple(1, FitWriter.Type.SINT32, semicircles(it.lon)),
                Triple(4, FitWriter.Type.UINT8, it.cadence?.toInt()), Triple(53, FitWriter.Type.UINT8, it.cadence?.let { c -> Math.round(c % 1 * 128) }),
            )
        }
        stops.forEach { stop ->
            message(21, Triple(TIME, FitWriter.Type.UINT32, begin + stop.first), Triple(0, FitWriter.Type.ENUM, 0), Triple(1, FitWriter.Type.ENUM, 4))
            message(21, Triple(TIME, FitWriter.Type.UINT32, begin + stop.last), Triple(0, FitWriter.Type.ENUM, 0), Triple(1, FitWriter.Type.ENUM, 0))
        }
        laps.forEach { message(19, Triple(TIME, FitWriter.Type.UINT32, begin + it)) }
        message(
            18, Triple(TIME, FitWriter.Type.UINT32, end), Triple(2, FitWriter.Type.UINT32, begin), Triple(5, FitWriter.Type.ENUM, sport), Triple(9, FitWriter.Type.UINT32, totalMetres?.let { Math.round(it * 100) }),
            Triple(8, FitWriter.Type.UINT32, totalSeconds?.let { Math.round(it * 1000) }), Triple(16, FitWriter.Type.UINT8, heart), Triple(22, FitWriter.Type.UINT16, ascent),
            Triple(6, FitWriter.Type.ENUM, kind),
        )
        message(34, Triple(TIME, FitWriter.Type.UINT32, end), Triple(5, FitWriter.Type.UINT32, utcOffset?.let { end + it }))
    }.bytes()
}

/** An even run: a point each second. */
fun steady(seconds: Int, metresPerSecond: Double, heart: Int? = 150, from: Sample = Sample(0, 0.0)) =
    (0..seconds).map { Sample(from.second + it, from.metres!! + it * metresPerSecond, heart) }
