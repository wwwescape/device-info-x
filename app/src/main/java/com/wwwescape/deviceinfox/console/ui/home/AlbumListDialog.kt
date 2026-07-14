package com.wwwescape.deviceinfox.console.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ReplyAll
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.wwwescape.deviceinfox.R
import com.wwwescape.deviceinfox.console.data.db.MessageDeliveryState
import com.wwwescape.deviceinfox.console.data.messaging.ConsoleMessage
import com.wwwescape.deviceinfox.console.data.messaging.MessageAttachment
import com.wwwescape.deviceinfox.console.data.messaging.MessageAttachmentKind
import com.wwwescape.deviceinfox.console.data.messaging.albumCounts
import com.wwwescape.deviceinfox.console.ui.components.annotateLinks

// Beyond these an item is trimmed rather than taking several screens, or shrinking to a sliver.
private const val MIN_ITEM_RATIO = 0.5f
private const val MAX_ITEM_RATIO = 2.5f

/** An album opened up, WhatsApp-style: its photos and videos one under the other, each with its
 * own text, time/ticks and reactions. Tapping one opens it full screen; long-pressing opens the
 * same menu as anywhere else in the chat. [messages] is the live, never-empty album without its
 * deleted items. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumListDialog(
    messages: List<ConsoleMessage>,
    initialMessageId: String,
    partnerDisplayName: String?,
    onDismiss: () -> Unit,
    onItemClick: (ConsoleMessage) -> Unit,
    onItemLongClick: (ConsoleMessage) -> Unit,
    onRemoveMyReaction: (ConsoleMessage) -> Unit,
    onReplyAlbum: () -> Unit,
) {
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = remember { messages.indexOfFirst { it.id == initialMessageId }.coerceAtLeast(0) },
    )
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = if (messages.first().isFromSelf) {
                                    stringResource(R.string.console_home_you_label)
                                } else {
                                    partnerDisplayName.orEmpty()
                                },
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = albumLabel(messages.albumCounts()),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                        }
                    },
                    actions = {
                        if (messages.any { it.isInteractive && it.isConfirmed }) {
                            IconButton(onClick = onReplyAlbum) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ReplyAll,
                                    contentDescription = stringResource(R.string.console_home_action_reply_album),
                                )
                            }
                        }
                    },
                )
            },
        ) { innerPadding ->
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.fillMaxSize().padding(innerPadding),
            ) {
                items(messages, key = { it.id }) { message ->
                    AlbumListItem(
                        message = message,
                        onClick = { onItemClick(message) },
                        onLongClick = { onItemLongClick(message) },
                        onRemoveMyReaction = { onRemoveMyReaction(message) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AlbumListItem(
    message: ConsoleMessage,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onRemoveMyReaction: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        message.attachment?.let { AlbumListMedia(it, onClick, onLongClick) }
        message.body?.takeIf { it.isNotBlank() }?.let { body ->
            Text(
                text = remember(body) { annotateLinks(body) },
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp),
            )
        }
        MessageFooterRow(message)
        if (message.deliveryState == MessageDeliveryState.FAILED) {
            Text(
                text = stringResource(R.string.console_home_message_not_sent),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.align(Alignment.End),
            )
        }
        MessageReactionPills(reactions = message.reactions, onTapMine = onRemoveMyReaction)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlbumListMedia(attachment: MessageAttachment, onClick: () -> Unit, onLongClick: () -> Unit) {
    // The stored size ignores a photo's rotation flag, so the loaded picture has the last word.
    var ratio by remember(attachment.filePath) {
        val width = attachment.widthPx ?: 0
        val height = attachment.heightPx ?: 0
        mutableFloatStateOf(if (width > 0 && height > 0) width.toFloat() / height else 1f)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(ratio.coerceIn(MIN_ITEM_RATIO, MAX_ITEM_RATIO))
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = attachment.filePath,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            onSuccess = { success ->
                val size = success.painter.intrinsicSize
                if (size.isSpecified && size.width > 0f && size.height > 0f) ratio = size.width / size.height
            },
            modifier = Modifier.fillMaxSize(),
        )
        if (attachment.kind == MessageAttachmentKind.VIDEO) {
            Icon(
                Icons.Rounded.PlayCircle,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(56.dp),
            )
        }
    }
}
