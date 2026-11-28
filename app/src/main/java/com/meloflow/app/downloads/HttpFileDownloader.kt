package com.meloflow.app.downloads

import com.meloflow.app.domain.model.DownloadFailure
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

class DownloadException(
    val failure: DownloadFailure,
    val retryable: Boolean,
    message: String? = null
) : IOException(message)

/**
 * Plain HTTP(S) file download with resume. It only fetches the exact URL a provider authorized:
 * no link extraction, no DRM handling. Resumes with a Range request when [partFile] already has bytes;
 * if the server ignores Range it restarts from zero.
 */
class HttpFileDownloader @Inject constructor() {

    /** @return final size of [partFile]. */
    suspend fun download(
        url: String,
        partFile: File,
        onProgress: suspend (downloaded: Long, total: Long?) -> Unit = { _, _ -> }
    ): Long = withContext(Dispatchers.IO) {
        partFile.parentFile?.mkdirs()
        attempt(url, partFile, allowRestartOn416 = true, onProgress = onProgress)
    }

    private suspend fun attempt(
        url: String,
        partFile: File,
        allowRestartOn416: Boolean,
        onProgress: suspend (Long, Long?) -> Unit
    ): Long {
        val startByte = if (partFile.exists()) partFile.length() else 0L
        val connection = try {
            (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = true
                setRequestProperty("Accept-Encoding", "identity")
                if (startByte > 0) setRequestProperty("Range", "bytes=$startByte-")
            }
        } catch (e: IOException) {
            throw DownloadException(DownloadFailure.UNKNOWN, retryable = false, message = e.message)
        }
        try {
            val code = try {
                connection.responseCode
            } catch (e: IOException) {
                throw DownloadException(DownloadFailure.NETWORK, retryable = true, message = e.message)
            }
            when {
                code == 416 && startByte > 0 && allowRestartOn416 -> {
                    partFile.delete()
                    return attempt(url, partFile, allowRestartOn416 = false, onProgress = onProgress)
                }
                code == 200 || code == 206 -> Unit
                code in 500..599 || code == 408 || code == 429 ->
                    throw DownloadException(DownloadFailure.NETWORK, retryable = true, message = "HTTP $code")
                else -> throw DownloadException(DownloadFailure.SOURCE_REJECTED, retryable = false, message = "HTTP $code")
            }

            val append = code == 206 && startByte > 0
            val offset = if (append) startByte else 0L // 200 means Range was ignored: start over
            val total = totalLength(connection, code, offset)
            ensureSpace(partFile, total?.minus(offset))
            return copy(connection, partFile, append, offset, total, onProgress)
        } finally {
            connection.disconnect()
        }
    }

    private suspend fun copy(
        connection: HttpURLConnection,
        partFile: File,
        append: Boolean,
        offset: Long,
        total: Long?,
        onProgress: suspend (Long, Long?) -> Unit
    ): Long {
        var downloaded = offset
        var lastReportNs = 0L
        var bytesSinceSpaceCheck = 0L
        val buffer = ByteArray(BUFFER_SIZE)
        try {
            connection.inputStream.use { input ->
                java.io.FileOutputStream(partFile, append).use { output ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val n = input.read(buffer)
                        if (n < 0) break
                        output.write(buffer, 0, n)
                        downloaded += n
                        bytesSinceSpaceCheck += n
                        if (bytesSinceSpaceCheck >= SPACE_CHECK_EVERY_BYTES) {
                            bytesSinceSpaceCheck = 0
                            if (freeSpace(partFile) < MIN_FREE_BYTES / 2) {
                                throw DownloadException(DownloadFailure.STORAGE_FULL, retryable = false)
                            }
                        }
                        val now = System.nanoTime()
                        if (now - lastReportNs >= REPORT_INTERVAL_NS) {
                            lastReportNs = now
                            onProgress(downloaded, total)
                        }
                    }
                }
            }
        } catch (e: DownloadException) {
            throw e
        } catch (e: IOException) {
            if (isNoSpace(e)) throw DownloadException(DownloadFailure.STORAGE_FULL, retryable = false, message = e.message)
            throw DownloadException(DownloadFailure.NETWORK, retryable = true, message = e.message)
        }
        if (total != null && downloaded != total) {
            // Connection ended early without an error: treat as a network drop and resume later.
            throw DownloadException(DownloadFailure.NETWORK, retryable = true, message = "incomplete: $downloaded/$total")
        }
        onProgress(downloaded, total ?: downloaded)
        return downloaded
    }

    private fun totalLength(connection: HttpURLConnection, code: Int, offset: Long): Long? {
        if (code == 206) {
            connection.getHeaderField("Content-Range")?.substringAfter('/', "")?.toLongOrNull()?.let { return it }
        }
        val length = connection.contentLengthLong
        return if (length >= 0) offset + length else null
    }

    private fun ensureSpace(partFile: File, remaining: Long?) {
        val needed = (remaining ?: 0L) + MIN_FREE_BYTES
        if (freeSpace(partFile) < needed) throw DownloadException(DownloadFailure.STORAGE_FULL, retryable = false)
    }

    private fun freeSpace(file: File): Long = (file.parentFile ?: file).usableSpace

    private fun isNoSpace(e: IOException): Boolean =
        e.message?.let { it.contains("ENOSPC") || it.contains("No space left", ignoreCase = true) } == true

    private companion object {
        const val CONNECT_TIMEOUT_MS = 15_000
        const val READ_TIMEOUT_MS = 30_000
        const val BUFFER_SIZE = 64 * 1024
        const val MIN_FREE_BYTES = 20L * 1024 * 1024
        const val SPACE_CHECK_EVERY_BYTES = 1024L * 1024
        const val REPORT_INTERVAL_NS = 250_000_000L
    }
}
