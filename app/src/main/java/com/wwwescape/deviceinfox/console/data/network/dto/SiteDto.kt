package com.wwwescape.deviceinfox.console.data.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Mirrors `app/schemas/site.py`'s `SiteOut`. All null when the server has no site configured. */
@Serializable
data class SiteOutDto(
    val url: String? = null,
    val name: String? = null,
    @SerialName("icon_version") val iconVersion: String? = null,
)
