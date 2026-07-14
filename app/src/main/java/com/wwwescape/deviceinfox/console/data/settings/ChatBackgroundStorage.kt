package com.wwwescape.deviceinfox.console.data.settings

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import androidx.exifinterface.media.ExifInterface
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
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return@withContext null
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

        // Power-of-two subsampling first (cheap, keeps peak memory low), exact scale after.
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_LONG_SIDE_PX) sample *= 2
        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return@withContext null

        val orientation = runCatching {
            resolver.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            }
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> { matrix.postRotate(90f); matrix.postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_TRANSVERSE -> { matrix.postRotate(270f); matrix.postScale(-1f, 1f) }
        }
        val longSide = maxOf(decoded.width, decoded.height)
        if (longSide > MAX_LONG_SIDE_PX) {
            val scale = MAX_LONG_SIDE_PX.toFloat() / longSide
            matrix.postScale(scale, scale)
        }
        val output = if (matrix.isIdentity) {
            decoded
        } else {
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                if (it !== decoded) decoded.recycle()
            }
        }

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
