package com.wwwescape.deviceinfox.console.data.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Mirrors `app/schemas/festivals.py`'s `FestivalOut`. Also what's kept on the device between
 * refreshes. [date] is ISO (`2027-01-26`); [iconPath] is relative to the API root. */
@Serializable
data class FestivalDto(
    val name: String,
    val date: String,
    val wishes: String,
    @SerialName("icon_path") val iconPath: String? = null,
)

@Serializable
data class FestivalListResponseDto(val items: List<FestivalDto> = emptyList())
