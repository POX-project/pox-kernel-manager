package com.pox.kernelmanager.data.repo

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.io.File
import java.net.ServerSocket
import kotlin.concurrent.thread

class ResumableDownloadTest {

    private val data = ByteArray(300_000) { (it * 31 % 251).toByte() }

    /** A server that hangs up after [cut] bytes on its first [drops] requests. */
    private fun serve(cut: Int, drops: Int, etag: () -> String, ranges: MutableList<String>): ServerSocket {
        val server = ServerSocket(0)
        thread(isDaemon = true) {
            var served = 0
            while (!server.isClosed) {
                val socket = runCatching { server.accept() }.getOrNull() ?: break
                socket.use {
                    val reader = it.getInputStream().bufferedReader()
                    val headers = generateSequence { reader.readLine()?.takeIf(String::isNotEmpty) }.toList()
                    fun header(name: String) = headers.firstOrNull { h -> h.startsWith("$name:", true) }
                        ?.substringAfter(':')?.trim()
                    val tag = etag()
                    val from = header("Range")?.takeIf { header("If-Range") == tag }
                        ?.removePrefix("bytes=")?.removeSuffix("-")?.toInt() ?: 0
                    ranges.add(header("Range").orEmpty())
                    val body = data.copyOfRange(from, data.size)
                    val status = if (from > 0) "206 Partial Content\r\nContent-Range: bytes $from-${data.size - 1}/${data.size}" else "200 OK"
                    val out = it.getOutputStream()
                    out.write("HTTP/1.1 $status\r\nETag: $tag\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n".toByteArray())
                    out.write(body, 0, if (served++ < drops) minOf(cut, body.size) else body.size)
                    out.flush()
                }
            }
        }
        return server
    }

    private fun temp() = File.createTempFile("pox", ".zip").apply { delete(); deleteOnExit() }

    @Test
    fun resumesAfterDroppedConnections() = runBlocking {
        val ranges = mutableListOf<String>()
        serve(cut = 100_000, drops = 2, etag = { "\"a\"" }, ranges = ranges).use { server ->
            val file = temp()
            downloadResumable(OkHttpClient(), "http://127.0.0.1:${server.localPort}/z", file, retryDelayMs = 0)
            assertArrayEquals(data, file.readBytes())
            assertEquals(listOf("", "bytes=100000-", "bytes=200000-"), ranges)
            assertFalse(File(file.path + ".part").exists())
        }
    }

    @Test
    fun startsOverWhenTheFileWasReplaced() = runBlocking {
        val ranges = mutableListOf<String>()
        serve(cut = 0, drops = 0, etag = { "\"new\"" }, ranges = ranges).use { server ->
            val file = temp()
            File(file.path + ".part").writeBytes(ByteArray(5000) { 7 })
            File(file.path + ".part.tag").writeText("\"old\"")
            downloadResumable(OkHttpClient(), "http://127.0.0.1:${server.localPort}/z", file, retryDelayMs = 0)
            assertArrayEquals(data, file.readBytes())
        }
    }
}
