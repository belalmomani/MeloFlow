package com.meloflow.app.downloads

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject

interface DownloadStorage {
    fun targetFor(mediaId: String, optionId: String): File
    /** Deletes the file and any partial file next to it. */
    fun delete(path: String)
}

/** App-specific storage: needs no permission, is removed on uninstall and respects scoped storage. */
class AppDownloadStorage @Inject constructor(
    @ApplicationContext private val context: Context
) : DownloadStorage {

    private val directory: File
        get() = File(context.getExternalFilesDir(null) ?: context.filesDir, "downloads").apply { mkdirs() }

    override fun targetFor(mediaId: String, optionId: String): File =
        File(directory, "${sanitize(mediaId)}_${sanitize(optionId)}.mp4")

    override fun delete(path: String) {
        File(path).delete()
        File(path + DownloadExecutor.PART_SUFFIX).delete()
    }

    private fun sanitize(value: String) = value.replace(Regex("[^A-Za-z0-9._-]"), "_")
}
