package com.wwwescape.deviceinfox.console.data.events

import android.content.Context
import coil.imageLoader
import coil.request.ImageRequest
import com.wwwescape.deviceinfox.console.data.network.ConsoleServerConfig
import com.wwwescape.deviceinfox.console.data.network.FestivalsApi
import com.wwwescape.deviceinfox.console.data.network.consoleApiCall
import com.wwwescape.deviceinfox.console.data.network.dto.FestivalDto
import com.wwwescape.deviceinfox.console.data.network.dto.FestivalListResponseDto
import com.wwwescape.deviceinfox.console.data.settings.ConsoleSettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/** A festival greeting, as configured on the couple's server. Without an [iconPath] the popup
 * shows a generic calendar icon. */
data class Festival(val name: String, val wishes: String, val iconPath: String?)

/** The couple's own festivals, which live as files on their server. The upcoming ones are kept on
 * the device too, so the popup shows at once and still works offline. The push on the same day is
 * the server's own doing and doesn't involve this. */
@Singleton
class FestivalRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val festivalsApi: FestivalsApi,
    private val settingsRepository: ConsoleSettingsRepository,
) {
    private val json = Json { ignoreUnknownKeys = true }

    /** The festival on [date] as last fetched, or null. With several on one day, the one listed
     * first on the server. */
    suspend fun festivalOn(date: LocalDate): Festival? = withContext(Dispatchers.Default) {
        val stored = settingsRepository.festivalsJson() ?: return@withContext null
        val items = runCatching { json.decodeFromString<FestivalListResponseDto>(stored).items }.getOrDefault(emptyList())
        items.firstOrNull { it.date == date.toString() }?.let { Festival(it.name, it.wishes, it.iconPath) }
    }

    /** Best-effort: on any failure the last fetched list stays. */
    suspend fun refresh() {
        val latest = runCatching { consoleApiCall { festivalsApi.list() } }.getOrNull() ?: return
        settingsRepository.setFestivalsJson(json.encodeToString(FestivalListResponseDto.serializer(), latest))
        preloadIcons(latest.items)
    }

    /** Puts the next few days' icons in Coil's disk cache, so the popup doesn't have to wait for
     * one. Icons already cached aren't downloaded again. */
    private fun preloadIcons(festivals: List<FestivalDto>) {
        val today = LocalDate.now()
        val soon = today.toString()..today.plusDays(PRELOAD_DAYS).toString()
        festivals.filter { it.date in soon }.mapNotNull { it.iconPath }.distinct().forEach { iconPath ->
            context.imageLoader.enqueue(ImageRequest.Builder(context).data(festivalIconUrl(iconPath)).build())
        }
    }

    private companion object {
        const val PRELOAD_DAYS = 3L
    }
}

/** `BaseUrlInterceptor` swaps in the server's real address, same as `assetImageUrl`. */
fun festivalIconUrl(iconPath: String): String = ConsoleServerConfig.PLACEHOLDER_BASE_URL + iconPath
