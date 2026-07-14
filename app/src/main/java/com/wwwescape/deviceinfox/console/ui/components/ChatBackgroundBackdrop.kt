package com.wwwescape.deviceinfox.console.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.wwwescape.deviceinfox.console.data.settings.ChatBackground
import java.io.File

/** Dark-theme dim over the wallpaper, like WhatsApp's default wallpaper dimming, so light
 * wallpapers don't glare behind dark bubbles at night. */
private const val DARK_THEME_DIM_ALPHA = 0.3f

/** The model Coil should load for [background], or null for [ChatBackground.None]. */
fun ChatBackground.imageModel(): Any? = when (this) {
    ChatBackground.None -> null
    is ChatBackground.Preset -> preset.drawableRes
    is ChatBackground.Custom -> File(filePath)
}

/** Draws the selected chat wallpaper, center-cropped to fill [modifier]'s bounds. Coil decodes it
 * at the on-screen size, not the 1440×3200 source size, so it stays light on memory. Draws
 * nothing for [ChatBackground.None]. */
@Composable
fun ChatBackgroundBackdrop(background: ChatBackground, modifier: Modifier = Modifier) {
    val model = background.imageModel() ?: return
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Box(modifier = modifier) {
        AsyncImage(
            model = model,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        if (isDarkTheme) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = DARK_THEME_DIM_ALPHA)))
        }
    }
}
