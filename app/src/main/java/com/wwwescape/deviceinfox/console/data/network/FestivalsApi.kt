package com.wwwescape.deviceinfox.console.data.network

import com.wwwescape.deviceinfox.console.data.network.dto.FestivalListResponseDto
import retrofit2.http.GET

/** Mirrors `app/api/v1/routers/festivals.py`. Icons aren't here: Coil loads them straight from the
 * server, see `festivalIconUrl`. */
interface FestivalsApi {
    @GET("festivals")
    suspend fun list(): FestivalListResponseDto
}
