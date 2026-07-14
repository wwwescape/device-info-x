package com.wwwescape.deviceinfox.console.data.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import com.wwwescape.deviceinfox.console.data.media.decodeUprightBitmap
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import java.io.InputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Private on-disk cache of the couple's two profile photos, one file each. A file is named after
 * its server media id, so a changed photo always gets a new path (Coil never shows a stale one)
 * and the name alone says whether the cached copy is current. The directory is in
 * `AccountRepository.PRIVATE_MEDIA_DIR_NAMES`, so a local wipe removes it too. */
@Singleton
class ProfilePhotoStorage @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val dir: File get() = File(context.filesDir, DIR_NAME)

    fun fileFor(isSelf: Boolean, mediaId: String): File = File(dir, prefix(isSelf) + mediaId)

    /** Null if [uri] isn't a readable image. */
    suspend fun loadForCrop(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        runCatching { context.contentResolver.decodeUprightBitmap(uri, MAX_CROP_SOURCE_PX) }.getOrNull()
    }

    /** Writes the [crop] square of [source] as a [PHOTO_SIZE_PX] WebP, ready to upload.
     * Re-encoding also drops any metadata (location, camera) the original carried. */
    suspend fun writeCropped(source: Bitmap, crop: Rect): File = withContext(Dispatchers.IO) {
        val output = Bitmap.createBitmap(PHOTO_SIZE_PX, PHOTO_SIZE_PX, Bitmap.Config.ARGB_8888)
        Canvas(output).drawBitmap(
            source,
            crop,
            Rect(0, 0, PHOTO_SIZE_PX, PHOTO_SIZE_PX),
            Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG),
        )
        val file = File(dir.apply { mkdirs() }, UPLOAD_FILE_NAME)
        @Suppress("DEPRECATION")
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP
        val written = file.outputStream().use { output.compress(format, WEBP_QUALITY, it) }
        output.recycle()
        if (!written) {
            file.delete()
            throw IOException("could not encode profile photo")
        }
        file
    }

    /** Turns the just-uploaded file into the cached photo for [mediaId]. */
    suspend fun adoptUploaded(uploaded: File, mediaId: String): String = withContext(Dispatchers.IO) {
        val target = fileFor(isSelf = true, mediaId)
        if (!uploaded.renameTo(target)) throw IOException("could not store profile photo")
        target.absolutePath
    }

    /** Downloads to a temp name first, so an interrupted download never looks like a valid photo. */
    suspend fun saveDownloaded(isSelf: Boolean, mediaId: String, input: InputStream): String = withContext(Dispatchers.IO) {
        val target = fileFor(isSelf, mediaId)
        val temp = File(dir.apply { mkdirs() }, "download.tmp")
        try {
            input.use { source -> temp.outputStream().use { source.copyTo(it) } }
            if (!temp.renameTo(target)) throw IOException("could not store profile photo")
        } finally {
            temp.delete()
        }
        target.absolutePath
    }

    /** Deletes this person's cached photos except [keepPath] (all of them when null). */
    suspend fun prune(isSelf: Boolean, keepPath: String?) = withContext(Dispatchers.IO) {
        dir.listFiles()
            ?.filter { it.name.startsWith(prefix(isSelf)) && it.absolutePath != keepPath }
            ?.forEach { it.delete() }
    }

    private fun prefix(isSelf: Boolean) = if (isSelf) "self_" else "partner_"

    companion object {
        const val DIR_NAME = "console_profile_photos"
        const val PHOTO_SIZE_PX = 640
        private const val UPLOAD_FILE_NAME = "upload.webp"
        private const val MAX_CROP_SOURCE_PX = 2048
        private const val WEBP_QUALITY = 90
    }
}
