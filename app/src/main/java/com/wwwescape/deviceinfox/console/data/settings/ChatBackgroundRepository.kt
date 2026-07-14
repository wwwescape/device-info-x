package com.wwwescape.deviceinfox.console.data.settings

import android.net.Uri
import com.wwwescape.deviceinfox.console.data.messaging.MediaStorage
import com.wwwescape.deviceinfox.console.data.network.ChatBackgroundApi
import com.wwwescape.deviceinfox.console.data.network.ConsoleWebSocketClient
import com.wwwescape.deviceinfox.console.data.network.MediaApi
import com.wwwescape.deviceinfox.console.data.network.consoleApiCall
import com.wwwescape.deviceinfox.console.data.network.dto.ChatBackgroundKindDto
import com.wwwescape.deviceinfox.console.data.network.dto.ChatBackgroundOutDto
import com.wwwescape.deviceinfox.console.data.network.dto.ChatBackgroundUpdateDto
import com.wwwescape.deviceinfox.console.data.network.dto.MediaCategoryDto
import com.wwwescape.deviceinfox.console.data.network.dto.isoDateTimeToEpochMillis
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement

/** The couple's shared chat wallpaper. Either partner can change it, and the newest change wins
 * on both phones (server `updated_at` decides; older updates are ignored).
 *
 * The local DataStore copy ([ConsoleSettingsRepository.chatBackground]) is what the UI draws, so
 * the wallpaper shows instantly and offline. It's kept in step with the server by:
 * - a fetch when this is first created and on every WebSocket (re)connect, which covers changes
 *   made while this phone's console was closed;
 * - the live `chat_background.updated` WS event;
 * - [refresh] from `ConsoleFcmService` on the silent `chat_background_updated` push.
 *
 * Presets only sync their key, since both apps bundle the images. A custom image is uploaded as
 * a `chat_background` media asset; the partner downloads it once into its own private storage. */
@Singleton
class ChatBackgroundRepository @Inject constructor(
    private val settings: ConsoleSettingsRepository,
    private val storage: ChatBackgroundStorage,
    private val api: ChatBackgroundApi,
    private val mediaApi: MediaApi,
    private val mediaStorage: MediaStorage,
    private val webSocketClient: ConsoleWebSocketClient,
    private val json: Json,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Serializes every write of the local copy, so a live event and a fetch can't interleave
     * (e.g. both downloading the same custom image). */
    private val applyMutex = Mutex()

    val background: Flow<ChatBackground> = settings.chatBackground
    val customImagePath: Flow<String?> = settings.chatBackgroundCustomPath

    init {
        scope.launch { runCatching { refresh() } }
        scope.launch { webSocketClient.connected.collect { runCatching { refresh() } } }
        scope.launch {
            webSocketClient.events.collect { event ->
                if (event.type != WS_EVENT_UPDATED) return@collect
                runCatching {
                    val payload = event.data["chat_background"] ?: return@runCatching
                    applyRemote(json.decodeFromJsonElement<ChatBackgroundOutDto>(payload))
                }
            }
        }
    }

    /** Fetches the couple's current background and applies it if it's newer than what's shown.
     * Fails quietly when unpaired or offline (the caller wraps it in `runCatching`). */
    suspend fun refresh() {
        applyRemote(consoleApiCall { api.get() })
    }

    /** None or a preset. Applied locally first so the change feels instant, then saved to the
     * server; on failure the previous choice is restored and the error rethrown. */
    suspend fun select(background: ChatBackground) {
        require(background !is ChatBackground.Custom) { "use selectCustom" }
        val previous = settings.chatBackground.first()
        settings.setChatBackground(background)
        try {
            val body = when (background) {
                is ChatBackground.Preset -> ChatBackgroundUpdateDto(ChatBackgroundKindDto.PRESET, presetKey = background.preset.key)
                else -> ChatBackgroundUpdateDto(ChatBackgroundKindDto.NONE)
            }
            applyRemote(consoleApiCall { api.set(body) })
        } catch (e: Exception) {
            settings.setChatBackground(previous)
            throw e
        }
    }

    /** Imports [uri], uploads it and makes it the couple's background. Returns false if the image
     * couldn't be decoded; throws on network/server errors. Nothing changes locally until the
     * server has accepted it, so a failure leaves the current background as it was. */
    suspend fun selectCustom(uri: Uri): Boolean {
        val path = storage.importCustom(uri) ?: return false
        try {
            val asset = mediaStorage.uploadToServer(path, "image/webp", MediaCategoryDto.CHAT_BACKGROUND)
            val dto = consoleApiCall {
                api.set(ChatBackgroundUpdateDto(ChatBackgroundKindDto.CUSTOM, mediaId = asset.id))
            }
            applyMutex.withLock {
                settings.setChatBackground(ChatBackground.Custom(path), asset.id, dto.updatedAt?.toEpochMillisOrNull())
                storage.pruneExcept(path)
            }
            return true
        } catch (e: Exception) {
            File(path).delete()
            throw e
        }
    }

    private suspend fun applyRemote(dto: ChatBackgroundOutDto) = applyMutex.withLock {
        val updatedAt = dto.updatedAt?.toEpochMillisOrNull()
        val lastApplied = settings.chatBackgroundRemoteUpdatedAt()
        if (updatedAt != null && lastApplied != null && updatedAt < lastApplied) return@withLock

        when (dto.kind) {
            ChatBackgroundKindDto.NONE -> settings.setChatBackground(ChatBackground.None, remoteUpdatedAt = updatedAt)
            ChatBackgroundKindDto.PRESET -> {
                // An unknown key (a wallpaper added in a newer app version) shows no wallpaper.
                val preset = dto.presetKey?.let { ChatBackgroundPreset.fromKey(it) }
                val background = preset?.let { ChatBackground.Preset(it) } ?: ChatBackground.None
                settings.setChatBackground(background, remoteUpdatedAt = updatedAt)
            }
            ChatBackgroundKindDto.CUSTOM -> {
                val mediaId = dto.mediaId
                if (mediaId == null) {
                    // The upload was deleted server-side (e.g. its owner wiped their data).
                    settings.setChatBackground(ChatBackground.None, remoteUpdatedAt = updatedAt)
                    return@withLock
                }
                val localPath = settings.chatBackgroundCustomPath.first()
                val path = if (localPath != null && settings.chatBackgroundCustomMediaId() == mediaId) {
                    localPath
                } else {
                    val body = consoleApiCall { mediaApi.download(mediaId) }
                    storage.saveDownloaded(body.byteStream())
                }
                settings.setChatBackground(ChatBackground.Custom(path), mediaId, updatedAt)
            }
        }
    }

    private fun String.toEpochMillisOrNull(): Long? = runCatching { isoDateTimeToEpochMillis() }.getOrNull()

    companion object {
        const val WS_EVENT_UPDATED = "chat_background.updated"
        const val PUSH_TYPE_UPDATED = "chat_background_updated"
    }
}
