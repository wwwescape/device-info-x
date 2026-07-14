package com.wwwescape.deviceinfox.console.data.settings

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import com.wwwescape.deviceinfox.console.data.media.decodeUprightBitmap
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.InputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Imports a user-picked chat wallpaper into app-private storage. The original is downscaled so
 * its longest side is at most [MAX_LONG_SIDE_PX], rotated upright, and re-encoded as WebP, which
 * also drops all EXIF metadata (location, camera, etc.). Each file gets a fresh name (so Coil
 * never serves a stale cached bitmap); [pruneExcept] removes the old one once the new choice is
 * confirmed, so only one is kept. The directory is in `AccountRepository.PRIVATE_MEDIA_DIR_NAMES`, so a local wipe
 * removes it too. */
@Singleton
class ChatBackgroundStorage @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val dir: File get() = File(context.filesDir, DIR_NAME)

    /** Returns the new file's absolute path, or null if the Uri couldn't be decoded as an image. */
    suspend fun importCustom(uri: Uri): String? = withContext(Dispatchers.IO) {
        val output = context.contentResolver.decodeUprightBitmap(uri, MAX_LONG_SIDE_PX) ?: return@withContext null

        val targetDir = dir.apply { mkdirs() }
        val file = File(targetDir, "custom_${System.currentTimeMillis()}.webp")
        val written = runCatching {
            file.outputStream().use { out ->
                @Suppress("DEPRECATION")
                val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP
                output.compress(format, WEBP_QUALITY, out)
            }
        }.getOrDefault(false)
        output.recycle()
        if (!written) {
            file.delete()
            return@withContext null
        }
        file.absolutePath
    }

    /** Deletes every custom file except [keepPath] (or all of them when null). Called once the
     * new choice is confirmed, so a failed upload can still fall back to the previous image. */
    suspend fun pruneExcept(keepPath: String?) = withContext(Dispatchers.IO) {
        dir.listFiles()?.filter { it.absolutePath != keepPath }?.forEach { it.delete() }
    }

    /** Saves the partner's custom wallpaper (already a re-encoded WebP from their device) as the
     * single local custom file, replacing any previous one. Returns its absolute path. */
    suspend fun saveDownloaded(input: InputStream): String = withContext(Dispatchers.IO) {
        val targetDir = dir.apply { mkdirs() }
        val file = File(targetDir, "custom_${System.currentTimeMillis()}.webp")
        try {
            input.use { source -> file.outputStream().use { source.copyTo(it) } }
        } catch (e: Exception) {
            file.delete()
            throw e
        }
        targetDir.listFiles()?.filter { it != file }?.forEach { it.delete() }
        file.absolutePath
    }

    suspend fun deleteCustom() = withContext(Dispatchers.IO) {
        dir.deleteRecursively()
    }

    companion object {
        const val DIR_NAME = "console_chat_background"
        private const val MAX_LONG_SIDE_PX = 2400
        private const val WEBP_QUALITY = 85
    }
}
