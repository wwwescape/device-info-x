package com.wwwescape.deviceinfox.console.data.profile

import android.graphics.Bitmap
import android.graphics.Rect
import android.net.Uri
import com.wwwescape.deviceinfox.console.data.db.PartnerDao
import com.wwwescape.deviceinfox.console.data.network.ConsoleWebSocketClient
import com.wwwescape.deviceinfox.console.data.network.MediaApi
import com.wwwescape.deviceinfox.console.data.network.UsersApi
import com.wwwescape.deviceinfox.console.data.network.consoleApiCall
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody

/** Keeps both people's profile photos in step with the server. `PartnerEntity.photoUri` holds the
 * path of the cached file, which is what every screen draws, so photos show instantly and offline.
 *
 * Refreshed when either profile row first appears (startup, pairing), on every WebSocket
 * (re)connect, on the live `profile.updated` event, and from `ConsoleFcmService` on the silent
 * `profile_updated` push. A photo is only downloaded when its media id has changed. */
@Singleton
class ProfilePhotoRepository @Inject constructor(
    private val partnerDao: PartnerDao,
    private val usersApi: UsersApi,
    private val mediaApi: MediaApi,
    private val storage: ProfilePhotoStorage,
    private val webSocketClient: ConsoleWebSocketClient,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Held across each fetch-and-apply, so a refresh that read the old id can't undo an upload
     * that finished in the meantime. */
    private val mutex = Mutex()

    val partnerPhotoPath: Flow<String?> = partnerDao.observePartner().map { it?.photoUri }.distinctUntilChanged()

    init {
        scope.launch {
            combine(partnerDao.observeSelf(), partnerDao.observePartner()) { self, partner -> self?.id to partner?.id }
                .distinctUntilChanged()
                .collect { (_, partnerId) ->
                    if (partnerId == null) runCatching { storage.prune(isSelf = false, keepPath = null) }
                    refresh()
                }
        }
        scope.launch { webSocketClient.connected.collect { refresh() } }
        scope.launch {
            webSocketClient.events.collect { event -> if (event.type == WS_EVENT_UPDATED) refresh() }
        }
    }

    /** Best effort. Each side is independent, so being unpaired doesn't stop your own photo. */
    suspend fun refresh() = mutex.withLock {
        runCatching { apply(isSelf = true, mediaId = consoleApiCall { usersApi.me() }.avatarMediaId) }
        runCatching { apply(isSelf = false, mediaId = consoleApiCall { usersApi.partner() }.avatarMediaId) }
        Unit
    }

    suspend fun loadForCrop(uri: Uri): Bitmap? = storage.loadForCrop(uri)

    /** Uploads the [crop] square of [source] as this user's photo. Nothing changes locally until
     * the server has accepted it; throws on failure. */
    suspend fun setOwnPhoto(source: Bitmap, crop: Rect) = mutex.withLock {
        val file: File = storage.writeCropped(source, crop)
        try {
            val part = MultipartBody.Part.createFormData("file", "avatar.webp", file.asRequestBody("image/webp".toMediaType()))
            val mediaId = checkNotNull(consoleApiCall { usersApi.uploadAvatar(part) }.avatarMediaId)
            show(isSelf = true, path = storage.adoptUploaded(file, mediaId))
        } finally {
            file.delete()
        }
    }

    private suspend fun apply(isSelf: Boolean, mediaId: String?) {
        val row = (if (isSelf) partnerDao.getSelf() else partnerDao.getPartner()) ?: return
        if (mediaId == null) {
            if (row.photoUri != null) show(isSelf, path = null)
            return
        }
        val cached = storage.fileFor(isSelf, mediaId)
        if (cached.exists()) {
            if (row.photoUri != cached.absolutePath) show(isSelf, cached.absolutePath)
            return
        }
        val body = consoleApiCall { mediaApi.download(mediaId) }
        show(isSelf, storage.saveDownloaded(isSelf, mediaId, body.byteStream()))
    }

    private suspend fun show(isSelf: Boolean, path: String?) {
        partnerDao.setPhotoUri(isSelf, path)
        storage.prune(isSelf, keepPath = path)
    }

    companion object {
        const val WS_EVENT_UPDATED = "profile.updated"
        const val PUSH_TYPE_UPDATED = "profile_updated"
    }
}
