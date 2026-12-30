package io.github.ppgerard.mevsme

import io.github.ppgerard.mevsme.watch.LARGEST
import io.github.ppgerard.mevsme.watch.readAtMost
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** What a website answers at an address: its code, and the page when the code is 200. [login] is "name:password". Without a connection: IOException. */
@Throws(IOException::class)
suspend fun ask(address: String, login: String? = null): Pair<Int, ByteArray?> = withContext(Dispatchers.IO) {
    val connection = URL(address).openConnection() as HttpURLConnection
    try {
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        if (login != null) connection.setRequestProperty("Authorization", "Basic " + Base64.getEncoder().encodeToString(login.toByteArray()))
        connection.setRequestProperty("User-Agent", "Android") // else the model of the phone
        connection.responseCode.let { it to if (it == 200) connection.inputStream.use { page -> page.readAtMost(LARGEST) } else null }
    } finally {
        connection.disconnect()
    }
}
