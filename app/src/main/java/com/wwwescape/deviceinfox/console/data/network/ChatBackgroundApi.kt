package com.wwwescape.deviceinfox.console.data.network

import com.wwwescape.deviceinfox.console.data.network.dto.ChatBackgroundOutDto
import com.wwwescape.deviceinfox.console.data.network.dto.ChatBackgroundUpdateDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PUT

/** Mirrors `app/api/v1/routers/chat_background.py`. One shared wallpaper per couple; a PUT
 * pushes `chat_background.updated` to the partner (WS, or a silent FCM data push). */
interface ChatBackgroundApi {
    @GET("chat-background")
    suspend fun get(): ChatBackgroundOutDto

    @PUT("chat-background")
    suspend fun set(@Body body: ChatBackgroundUpdateDto): ChatBackgroundOutDto
}
