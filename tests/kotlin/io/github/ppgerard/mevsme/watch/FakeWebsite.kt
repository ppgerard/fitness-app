package io.github.ppgerard.mevsme.watch

import java.net.ServerSocket
import kotlin.concurrent.thread

/** Stands for intervals.icu on this computer. [answers] gives a code and a body for a path; what was asked is in [asked], with its key. */
class FakeWebsite(private val answers: (String) -> Pair<Int, ByteArray>) : AutoCloseable {
    private val server = ServerSocket(0)
    val address = "http://localhost:${server.localPort}"
    val asked = java.util.Collections.synchronizedList(mutableListOf<Pair<String, String?>>())

    init {
        thread(isDaemon = true) {
            while (true) {
                val client = try { server.accept() } catch (_: java.io.IOException) { return@thread }
                client.use {
                    val lines = generateSequence(it.getInputStream().bufferedReader()::readLine).takeWhile(String::isNotEmpty).toList()
                    val path = lines.first().split(" ")[1]
                    asked += path to lines.find { line -> line.startsWith("Authorization: Basic ") }?.substringAfterLast(" ")?.let { key -> String(java.util.Base64.getDecoder().decode(key)) }
                    val (code, body) = answers(path)
                    it.getOutputStream().run { write("HTTP/1.1 $code Told\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n".toByteArray()); write(body); flush() }
                }
            }
        }
    }

    override fun close() = server.close()
}
