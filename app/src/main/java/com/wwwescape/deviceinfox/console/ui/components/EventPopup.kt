package com.wwwescape.deviceinfox.console.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.wwwescape.deviceinfox.R
import com.wwwescape.deviceinfox.console.data.events.festivalIconUrl

/**
 * Shared "greeting" popup — a title, an icon in a themed circle, a main message, and an optional
 * second line underneath. Used for both the birthday popup and the festival
 * popup ([com.wwwescape.deviceinfox.console.ui.tabs.ConsoleTabsScreen]), which are
 * otherwise the same shape (title/icon/message), differing only in which icon and text they pass
 * in — birthday's [secondaryMessage] is the account holder's own optional custom note from
 * Settings, festivals never pass one.
 *
 * [icon] is [BirthdayIcon] or [FestivalIcon], and fills the circle's content area.
 */
@Composable
fun EventPopup(
    icon: @Composable () -> Unit,
    title: String,
    message: String,
    onDismiss: () -> Unit,
    secondaryMessage: String? = null,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.console_event_popup_dismiss))
            }
        },
        title = {
            Text(text = title, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(16.dp),
                ) {
                    icon()
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(text = message, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
                if (!secondaryMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = secondaryMessage,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
    )
}

/** An [Image], not an [Icon]: it's a full-color illustration, which `Icon` would tint. */
@Composable
fun BirthdayIcon() {
    Image(painter = painterResource(R.drawable.birthday), contentDescription = null, modifier = Modifier.fillMaxSize())
}

/** The festival's icon from the server, or a generic calendar if it has none or it can't load. */
@Composable
fun FestivalIcon(iconPath: String?) {
    var hasFailed by remember(iconPath) { mutableStateOf(false) }
    if (iconPath == null || hasFailed) {
        Icon(
            imageVector = Icons.Rounded.CalendarMonth,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.fillMaxSize(),
        )
    } else {
        AsyncImage(
            model = festivalIconUrl(iconPath),
            contentDescription = null,
            onError = { hasFailed = true },
            modifier = Modifier.fillMaxSize(),
        )
    }
}
