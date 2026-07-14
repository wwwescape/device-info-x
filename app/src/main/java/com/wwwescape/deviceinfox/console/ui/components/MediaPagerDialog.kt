package com.wwwescape.deviceinfox.console.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddReaction
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.wwwescape.deviceinfox.R
import com.wwwescape.deviceinfox.console.data.messaging.ConsoleMessage
import com.wwwescape.deviceinfox.console.data.messaging.MessageAttachment
import com.wwwescape.deviceinfox.console.data.messaging.MessageAttachmentKind

/** Reply and quick reactions from inside the viewer, acting on whichever item is showing. */
class MediaViewerChatActions(
    val reactionEmojis: List<String>,
    val onReply: (ConsoleMessage, String) -> Unit,
    val onReact: (ConsoleMessage, String) -> Unit,
)

/** Full-screen swipeable media viewer shared by Messages (`HomeScreen`'s in-chat image/video tap)
 * and the Shared Media grid (`ConversationMediaScreen`) — swiping left/right at 1x zoom moves to
 * the next/previous image or video in [messages], whichever order the caller already has them in
 * (chat order for Messages, newest-first for Shared Media); pinching still zooms an image without
 * leaving its page, per [ZoomableImage]'s own doc comment. Documents are excluded from the page
 * list entirely — they're download-only, no viewer, matching `DocumentAttachmentRow`'s existing
 * convention, so a document is never what opens this dialog to begin with. Export shows
 * [ExportWarningDialog] first, same as every other Export entry point in the app — [onExportVideo]
 * takes the owning message id (unlike [onExportImage], since a video's bytes may still need a
 * lazy download the caller resolves via `HomeViewModel.exportVideo`, mirroring `exportDocument`'s
 * shape rather than requiring this dialog to track its own local-path state per page).
 *
 * The current item's text shows below it — below rather than over it, so it never covers a video's
 * own controls. [chatActions] (Messages only) adds the reply box and quick reactions there too. */
@Composable
fun MediaPagerDialog(
    messages: List<ConsoleMessage>,
    initialMessageId: String,
    onDismiss: () -> Unit,
    onExportImage: (MessageAttachment, Uri) -> Unit,
    onExportVideo: (String, MessageAttachment, Uri) -> Unit,
    onPickerLaunch: () -> Unit,
    onPickerResult: () -> Unit,
    ensureVideoDownloaded: suspend (String, MessageAttachment) -> String?,
    onSaveToVault: ((String, MessageAttachment) -> Unit)? = null,
    pendingVaultSaveMessageIds: Set<String> = emptySet(),
    onSetAsProfilePhoto: ((MessageAttachment) -> Unit)? = null,
    chatActions: MediaViewerChatActions? = null,
) {
    val pageMessages = remember(messages) {
        // Tombstones keep their attachment row (for Undo) but must never be swipeable-to.
        messages.filter { it.attachment != null && it.attachment.kind != MessageAttachmentKind.DOCUMENT && !it.isDeleted }
    }
    if (pageMessages.isEmpty()) {
        onDismiss()
        return
    }
    val initialPage = remember(pageMessages, initialMessageId) {
        pageMessages.indexOfFirst { it.id == initialMessageId }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(initialPage = initialPage) { pageMessages.size }
    val zoomedPages = remember { mutableStateMapOf<Int, Boolean>() }
    val currentMessage = pageMessages[pagerState.currentPage.coerceIn(pageMessages.indices)]
    val currentAttachment = currentMessage.attachment ?: return
    var showExportWarning by remember { mutableStateOf(false) }
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(currentAttachment.mimeType),
    ) { uri ->
        onPickerResult()
        if (uri != null) {
            if (currentAttachment.kind == MessageAttachmentKind.VIDEO) {
                onExportVideo(currentMessage.id, currentAttachment, uri)
            } else {
                onExportImage(currentAttachment, uri)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Column(modifier = Modifier.fillMaxSize().background(Color.Black).systemBarsPadding().imePadding()) {
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = zoomedPages[pagerState.currentPage] != true,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val pageMessage = pageMessages[page]
                val attachment = pageMessage.attachment ?: return@HorizontalPager
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (attachment.kind == MessageAttachmentKind.VIDEO) {
                        VideoPlayerPage(
                            parentId = pageMessage.id,
                            initialLocalPath = attachment.localVideoFilePath,
                            ensureDownloaded = { ensureVideoDownloaded(pageMessage.id, attachment) },
                        )
                    } else {
                        ZoomableImage(
                            model = attachment.filePath,
                            contentDescription = null,
                            onZoomedChanged = { zoomed -> zoomedPages[page] = zoomed },
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.console_pin_cancel), tint = Color.White)
                }
                Row {
                    if (onSetAsProfilePhoto != null && currentAttachment.kind == MessageAttachmentKind.IMAGE) {
                        IconButton(onClick = { onSetAsProfilePhoto(currentAttachment) }) {
                            Icon(
                                Icons.Rounded.AccountCircle,
                                contentDescription = stringResource(R.string.console_profile_photo_set_action),
                                tint = Color.White,
                            )
                        }
                    }
                    onSaveToVault?.let { save ->
                        IconButton(
                            onClick = { save(currentMessage.id, currentAttachment) },
                            enabled = currentMessage.id !in pendingVaultSaveMessageIds,
                        ) {
                            Icon(
                                Icons.Rounded.PhotoLibrary,
                                contentDescription = stringResource(R.string.console_home_save_to_vault_action),
                                tint = Color.White,
                            )
                        }
                    }
                    IconButton(onClick = { showExportWarning = true }) {
                        Icon(
                            Icons.Rounded.Download,
                            contentDescription = stringResource(
                                if (currentAttachment.kind == MessageAttachmentKind.VIDEO) {
                                    R.string.console_home_export_video_action
                                } else {
                                    R.string.console_home_export_image_action
                                },
                            ),
                            tint = Color.White,
                        )
                    }
                }
            }
        }
        currentMessage.body?.takeIf { it.isNotBlank() }?.let { body ->
            Text(
                text = remember(body) { annotateLinks(body) },
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                // A very long message scrolls instead of squeezing the photo away.
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 140.dp)
                    .verticalScroll(remember(currentMessage.id) { ScrollState(0) })
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        // Neither works on a message the server doesn't have (yet), or has deleted.
        if (chatActions != null && currentMessage.isInteractive && currentMessage.isConfirmed) {
            ViewerChatBar(currentMessage, chatActions)
        }
        }
    }

    if (showExportWarning) {
        ExportWarningDialog(
            onConfirm = {
                showExportWarning = false
                onPickerLaunch()
                exportLauncher.launch(defaultExportFileName(currentAttachment))
            },
            onDismiss = { showExportWarning = false },
        )
    }
}

/** A tap on an emoji sets it, or removes it if it's already this user's own reaction. */
@Composable
private fun ViewerChatBar(message: ConsoleMessage, actions: MediaViewerChatActions) {
    var showReactions by remember { mutableStateOf(false) }
    // Not keyed on the message: swiping to compare photos shouldn't lose a half-typed reply.
    var text by remember { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp)) {
        if (showReactions) {
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            ) {
                actions.reactionEmojis.forEach { emoji ->
                    Text(
                        text = emoji,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (emoji == message.myReaction) Color.White.copy(alpha = 0.25f) else Color.Transparent)
                            .clickable {
                                showReactions = false
                                actions.onReact(message, emoji)
                            }
                            .padding(6.dp),
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(stringResource(R.string.console_home_action_reply)) },
                maxLines = 4,
                shape = RoundedCornerShape(24.dp),
                colors = TextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = Color.White,
                    focusedPlaceholderColor = Color.White.copy(alpha = 0.6f),
                    unfocusedPlaceholderColor = Color.White.copy(alpha = 0.6f),
                    focusedContainerColor = Color(0xFF2A2A2A),
                    unfocusedContainerColor = Color(0xFF2A2A2A),
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                modifier = Modifier.weight(1f),
            )
            if (text.isNotBlank()) {
                IconButton(onClick = { actions.onReply(message, text) }) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(R.string.console_home_send_action),
                        tint = Color.White,
                    )
                }
            } else {
                IconButton(onClick = { showReactions = !showReactions }) {
                    // This user's own reaction doubles as the button once there is one.
                    val mine = message.myReaction
                    if (mine != null) {
                        Text(text = mine, style = MaterialTheme.typography.titleLarge)
                    } else {
                        Icon(
                            Icons.Rounded.AddReaction,
                            contentDescription = stringResource(R.string.console_media_viewer_react_action),
                            tint = Color.White,
                        )
                    }
                }
            }
        }
    }
}
