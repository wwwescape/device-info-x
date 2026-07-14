package com.wwwescape.deviceinfox.console.data.network

import com.wwwescape.deviceinfox.console.data.network.dto.SiteOutDto
import retrofit2.http.GET

/** Mirrors `app/api/v1/routers/site.py`. The icon (`site/icon`) isn't here: Coil loads it straight
 * from the server, see `siteIconUrl`. */
interface SiteApi {
    @GET("site")
    suspend fun get(): SiteOutDto
}
