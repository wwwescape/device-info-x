package com.wwwescape.deviceinfox.console.data.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Mirrors `app/models/chat_background.py`'s `ChatBackgroundKind`. */
@Serializable
enum class ChatBackgroundKindDto {
    @SerialName("none") NONE,
    @SerialName("preset") PRESET,
    @SerialName("custom") CUSTOM,
}

@Serializable
data class ChatBackgroundUpdateDto(
    val kind: ChatBackgroundKindDto,
    @SerialName("preset_key") val presetKey: String? = null,
    @SerialName("media_id") val mediaId: String? = null,
)

/** [updatedAt] is null when the couple has never set a background. */
@Serializable
data class ChatBackgroundOutDto(
    val kind: ChatBackgroundKindDto,
    @SerialName("preset_key") val presetKey: String? = null,
    @SerialName("media_id") val mediaId: String? = null,
    @SerialName("updated_by") val updatedBy: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
)
