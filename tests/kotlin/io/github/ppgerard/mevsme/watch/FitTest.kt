package io.github.ppgerard.mevsme.watch

import io.github.ppgerard.mevsme.watch.FitWriter.Type.UINT16
import io.github.ppgerard.mevsme.watch.FitWriter.Type.UINT32
import io.github.ppgerard.mevsme.watch.FitWriter.Type.UINT8
import java.nio.ByteOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FitTest {
    private fun problem(bytes: ByteArray) = runCatching { readFit(bytes) }.exceptionOrNull().let { (it as UnreadableFile).message }

    @Test fun `values are read in both byte orders, and a missing one is absent`() {
        listOf(ByteOrder.LITTLE_ENDIAN, ByteOrder.BIG_ENDIAN).forEach { order ->
            val message = readFit(FitWriter(order).message(20, Triple(TIME, UINT32, 1_000_000_000), Triple(2, UINT16, 3015), Triple(3, UINT8, null)).bytes()).single()
            assertEquals(20, message.kind)
            assertEquals(1e9, message[TIME]!!, 0.0)
            assertEquals("3015 / 5 - 500", 103.0, message.scaled(2, 5.0, 500.0)!!, 1e-9)
            assertNull(message[3])
        }
    }

    @Test fun `the short form of the time goes round every 32 seconds`() {
        val start = 1_000_000_024L // 24 in the last 5 bits
        val file = FitWriter().message(20, Triple(TIME, UINT32, start), Triple(3, UINT8, 100)).message(20, Triple(3, UINT8, 101), local = 1)
        listOf(3L, 9L, 9L, 30L).forEach { file.compressed(1, start + it, Triple(3, UINT8, 102)) }
        assertEquals(listOf(0.0, 3.0, 9.0, 9.0, 30.0), readFit(file.bytes()).mapNotNull { it[TIME] }.map { it - start })
    }

    @Test fun `the fields of other apps are skipped`() {
        val file = FitWriter().message(20, Triple(3, UINT8, 100), developer = 5).message(20, Triple(3, UINT8, 101))
        assertEquals(listOf(100.0, 101.0), readFit(file.bytes()).map { it[3] })
    }

    @Test fun `a file that is not whole is refused, with the reason`() {
        val good = FitWriter().message(20, Triple(3, UINT8, 100), Triple(TIME, UINT32, 5)).bytes()
        assertEquals("it is not a FIT file", problem("<?xml version='1.0'?><gpx></gpx>".toByteArray()))
        (0 until good.size).forEach { size -> assertEquals("$size bytes", "the file is cut", problem(good.copyOf(size))) }
        (14 until good.size).forEach { i -> assertEquals("byte $i", "the file is damaged", problem(good.copyOf().also { it[i] = (it[i] + 1).toByte() })) }
    }
}
