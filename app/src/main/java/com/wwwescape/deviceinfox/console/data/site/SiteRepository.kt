package com.wwwescape.deviceinfox.console.data.site

import com.wwwescape.deviceinfox.console.data.network.ConsoleApiException
import com.wwwescape.deviceinfox.console.data.network.ConsoleServerConfig
import com.wwwescape.deviceinfox.console.data.network.SiteApi
import com.wwwescape.deviceinfox.console.data.network.consoleApiCall
import com.wwwescape.deviceinfox.console.data.settings.ConsoleSettingsRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** The couple's own website, as configured on their server. [name] is null if they didn't give it
 * one; [iconVersion] changes whenever its icon might have. */
data class ConsoleSite(val url: String, val name: String?, val iconVersion: String)

/** Keeps the last known [site] on the device, so its Settings tile is there straight away (and
 * offline) instead of popping in after a request. */
@Singleton
class SiteRepository @Inject constructor(
    private val siteApi: SiteApi,
    private val settingsRepository: ConsoleSettingsRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Null when the server has no site configured. */
    val site: StateFlow<ConsoleSite?> = settingsRepository.site.stateIn(scope, SharingStarted.Eagerly, null)

    /** Called when Settings opens, the only place the site is shown. Best-effort: on a failure
     * the last known site stays, except a 404, which means a server too old to have this. */
    suspend fun refresh() {
        val latest = try {
            val response = consoleApiCall { siteApi.get() }
            response.url?.takeIf { it.startsWith("https://") }?.let { ConsoleSite(it, response.name, response.iconVersion.orEmpty()) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: ConsoleApiException) {
            if (e.httpStatusCode != 404) return
            null
        } catch (_: Exception) {
            return
        }
        settingsRepository.setSite(latest)
    }
}

/** The tile's icon, served by the couple's server. `BaseUrlInterceptor` swaps in its real address,
 * same as `assetImageUrl`. */
fun siteIconUrl(site: ConsoleSite): String =
    ConsoleServerConfig.PLACEHOLDER_BASE_URL + "site/icon?v=" + site.iconVersion
