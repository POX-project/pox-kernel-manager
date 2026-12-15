package com.pox.kernelmanager.data.repo

import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

private class HttpError(message: String) : IOException(message)

/**
 * Downloads [url] to [destination], continuing where a dropped connection or an earlier run
 * stopped. Bytes collect in `<name>.part` and the file only gets its real name once complete.
 * A part is resumed only with the server's validator, so a replaced file is fetched afresh.
 */
internal suspend fun downloadResumable(
    client: OkHttpClient,
    url: String,
    destination: File,
    attempts: Int = 5,
    retryDelayMs: Long = 2000,
    onProgress: suspend (done: Long, total: Long) -> Unit = { _, _ -> }
) {
    destination.parentFile?.mkdirs()
    val part = File(destination.path + ".part")
    val tag = File(destination.path + ".part.tag")
    var failed = 0
    while (true) {
        val before = part.length()
        try {
            val saved = if (tag.exists()) tag.readText() else ""
            val from = if (saved.isNotEmpty()) part.length() else 0L
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "PoxKernelManager-Android")
                // Ranges count bytes of the file itself, never of a compressed transfer
                .header("Accept-Encoding", "identity")
                .apply { if (from > 0) header("Range", "bytes=$from-").header("If-Range", saved) }
                .build()

            client.newCall(request).execute().use { response ->
                if (response.code == 416) {
                    part.delete()
                    tag.delete()
                    throw IOException("The partial download no longer matches the file")
                }
                if (!response.isSuccessful) throw HttpError("Download failed with HTTP ${response.code}")
                val resumed = response.code == 206
                if (resumed && response.header("Content-Range")?.startsWith("bytes $from-") != true) {
                    part.delete()
                    tag.delete()
                    throw IOException("The server resumed from the wrong place")
                }
                val body = response.body
                var done = if (resumed) from else 0L
                val total = body.contentLength().let { if (it < 0) -1L else it + done }
                if (!resumed) {
                    part.delete()
                    // A weak validator may not be used with If-Range
                    val validator = response.header("ETag")?.takeUnless { it.startsWith("W/") }
                        ?: response.header("Last-Modified")
                    tag.writeText(validator.orEmpty())
                }
                body.byteStream().use { input ->
                    FileOutputStream(part, resumed).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            done += read
                            onProgress(done, total)
                        }
                    }
                }
                if (total >= 0 && done != total) throw IOException("Connection closed early")
            }

            destination.delete()
            if (!part.renameTo(destination)) throw HttpError("Could not save ${destination.name}")
            tag.delete()
            return
        } catch (e: HttpError) {
            throw e
        } catch (e: IOException) {
            // Only attempts that got nowhere count against the limit
            if (part.length() > before) failed = 0 else failed++
            if (failed >= attempts) throw e
            kotlinx.coroutines.delay(retryDelayMs)
        }
    }
}
