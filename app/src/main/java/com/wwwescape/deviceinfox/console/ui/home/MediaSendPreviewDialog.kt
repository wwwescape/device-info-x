package com.wwwescape.deviceinfox.console.ui.home

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.wwwescape.deviceinfox.R
import com.wwwescape.deviceinfox.console.data.messaging.MessageAttachmentKind
import com.wwwescape.deviceinfox.console.ui.components.VideoPlayer
import com.wwwescape.deviceinfox.console.ui.components.ZoomableImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val BAR_COLOR = Color(0xFF2A2A2A)
private val THUMBNAIL_SIZE = 52.dp

/** The full-screen step between picking photos/videos/a document and sending them: swipe through
 * the items, add or remove some, and type the message that goes with them. With several items the
 * icon left of the message box switches between one message for all of them and one per item (see
 * [MediaDraft]). Always on black like the media viewer, whatever the app theme.
 *
 * A [Dialog], so its window inherits the console's FLAG_SECURE. */
@Composable
fun MediaSendPreviewDialog(
    draft: MediaDraft,
    onTextChange: (itemId: String, text: String) -> Unit,
    onTogglePerItemText: () -> Unit,
    onAddItems: (List<Uri>) -> Unit,
    onRemoveItem: (itemId: String) -> Unit,
    loadDocumentName: suspend (Uri) -> String?,
    onPickerLaunch: () -> Unit,
    onPickerResult: () -> Unit,
    onCancel: () -> Unit,
    onSend: () -> Unit,
) {
    val addLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(MEDIA_SELECTION_LIMIT),
    ) { uris ->
        onPickerResult()
        if (uris.isNotEmpty()) onAddItems(uris)
    }
    val items = draft.items
    val pagerState = rememberPagerState { items.size }
    val currentItem = items[pagerState.currentPage.coerceIn(items.indices)]
    val zoomedItems = remember { mutableStateMapOf<String, Boolean>() }
    val scope = rememberCoroutineScope()

    // Shows what was just added.
    var knownItemCount by remember { mutableStateOf(items.size) }
    LaunchedEffect(items.size) {
        if (items.size > knownItemCount) pagerState.animateScrollToPage(knownItemCount)
        knownItemCount = items.size
    }

    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnClickOutside = false,
        ),
    ) {
        Column(modifier = Modifier.fillMaxSize().background(Color.Black).systemBarsPadding().imePadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onCancel) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.console_pin_cancel), tint = Color.White)
                }
                if (items.size > 1) {
                    IconButton(onClick = { onRemoveItem(currentItem.id) }) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = stringResource(R.string.console_media_send_remove_action),
                            tint = Color.White,
                        )
                    }
                }
            }
            HorizontalPager(
                state = pagerState,
                key = { page -> items.getOrNull(page)?.id ?: page },
                userScrollEnabled = zoomedItems[currentItem.id] != true,
                modifier = Modifier.fillMaxWidth().weight(1f),
            ) { page ->
                val item = items.getOrNull(page) ?: return@HorizontalPager
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    when (item.kind) {
                        MessageAttachmentKind.VIDEO -> VideoPlayer(uri = item.uri, autoPlay = false)
                        MessageAttachmentKind.DOCUMENT -> DocumentPreview(item.uri, loadDocumentName)
                        MessageAttachmentKind.IMAGE -> ZoomableImage(
                            model = item.uri,
                            contentDescription = null,
                            onZoomedChanged = { zoomed -> zoomedItems[item.id] = zoomed },
                        )
                    }
                }
            }
            if (currentItem.kind != MessageAttachmentKind.DOCUMENT) {
                ThumbnailStrip(
                    draft = draft,
                    currentItemId = currentItem.id,
                    onSelect = { index -> scope.launch { pagerState.animateScrollToPage(index) } },
                    onAdd = {
                        onPickerLaunch()
                        addLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                    },
                )
            }
            MessageRow(
                draft = draft,
                currentItemId = currentItem.id,
                onTextChange = onTextChange,
                onTogglePerItemText = {
                    // The shared message lands on the first item, so show that one.
                    val showFirst = !draft.isPerItemText && draft.combinedText.isNotEmpty()
                    onTogglePerItemText()
                    if (showFirst) scope.launch { pagerState.animateScrollToPage(0) }
                },
                onSend = onSend,
            )
        }
    }
}

@Composable
private fun ThumbnailStrip(draft: MediaDraft, currentItemId: String, onSelect: (Int) -> Unit, onAdd: () -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (draft.items.size > 1) {
            itemsIndexed(draft.items, key = { _, item -> item.id }) { index, item ->
                val borderColor = if (item.id == currentItemId) MaterialTheme.colorScheme.primary else Color.Transparent
                Box(
                    modifier = Modifier
                        .size(THUMBNAIL_SIZE)
                        .clip(RoundedCornerShape(8.dp))
                        .background(BAR_COLOR)
                        .border(2.dp, borderColor, RoundedCornerShape(8.dp))
                        .clickable { onSelect(index) },
                ) {
                    if (item.kind == MessageAttachmentKind.VIDEO) {
                        VideoThumbnail(item.uri)
                    } else {
                        AsyncImage(
                            model = item.uri,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().padding(2.dp).clip(RoundedCornerShape(6.dp)),
                        )
                    }
                    // Which items already have their own message.
                    if (draft.isPerItemText && item.text.isNotBlank()) {
                        Icon(
                            Icons.Rounded.ChatBubble,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp).size(14.dp),
                        )
                    }
                }
            }
        }
        if (draft.items.size < MEDIA_SELECTION_LIMIT) {
            item(key = "add") {
                IconButton(onClick = onAdd, modifier = Modifier.size(THUMBNAIL_SIZE).clip(RoundedCornerShape(8.dp)).background(BAR_COLOR)) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.console_media_send_add_action),
                        tint = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageRow(
    draft: MediaDraft,
    currentItemId: String,
    onTextChange: (itemId: String, text: String) -> Unit,
    onTogglePerItemText: () -> Unit,
    onSend: () -> Unit,
) {
    // Keyed on whose text this box is showing, so swiping between items (or switching modes) loads
    // that text, while typing keeps the cursor and IME composition intact.
    val textOwnerId = if (draft.isPerItemText) currentItemId else null
    var fieldValue by remember(textOwnerId) {
        val text = draft.textFor(currentItemId)
        mutableStateOf(TextFieldValue(text, selection = TextRange(text.length)))
    }
    val hasSeveral = draft.items.size > 1
    Row(
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(24.dp)).background(BAR_COLOR),
        ) {
            if (hasSeveral) {
                IconButton(onClick = onTogglePerItemText) {
                    Icon(
                        if (draft.isPerItemText) Icons.Rounded.Photo else Icons.Rounded.Collections,
                        contentDescription = stringResource(
                            if (draft.isPerItemText) R.string.console_media_send_shared_action else R.string.console_media_send_per_item_action,
                        ),
                        tint = Color.White,
                    )
                }
            }
            TextField(
                value = fieldValue,
                onValueChange = {
                    fieldValue = it
                    onTextChange(currentItemId, it.text)
                },
                placeholder = {
                    Text(
                        stringResource(
                            when {
                                !hasSeveral -> R.string.console_home_composer_hint
                                draft.isPerItemText -> R.string.console_media_send_hint_per_item
                                else -> R.string.console_media_send_hint_all
                            },
                        ),
                    )
                },
                maxLines = 4,
                colors = TextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = Color.White,
                    focusedPlaceholderColor = Color.White.copy(alpha = 0.6f),
                    unfocusedPlaceholderColor = Color.White.copy(alpha = 0.6f),
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        FilledIconButton(onClick = onSend, shape = CircleShape, modifier = Modifier.size(48.dp)) {
            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = stringResource(R.string.console_home_send_action))
        }
    }
}

@Composable
private fun DocumentPreview(uri: Uri, loadDocumentName: suspend (Uri) -> String?) {
    val name by produceState<String?>(null, uri) { value = loadDocumentName(uri) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
        Icon(
            Icons.AutoMirrored.Rounded.InsertDriveFile,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(72.dp),
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = name ?: stringResource(R.string.console_home_document_generic_name),
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A frame of a not-yet-copied video. Coil has no video decoder in this app, so it's read here. */
@Composable
private fun VideoThumbnail(uri: Uri) {
    val context = LocalContext.current
    val frame by produceState<Bitmap?>(null, uri) { value = withContext(Dispatchers.IO) { loadVideoFrame(context, uri) } }
    Box(modifier = Modifier.fillMaxSize().padding(2.dp).clip(RoundedCornerShape(6.dp)), contentAlignment = Alignment.Center) {
        frame?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
    }
}

private const val VIDEO_FRAME_SIZE_PX = 256

private fun loadVideoFrame(context: Context, uri: Uri): Bitmap? = runCatching {
    val retriever = MediaMetadataRetriever()
    try {
        retriever.setDataSource(context, uri)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            retriever.getScaledFrameAtTime(
                0,
                MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                VIDEO_FRAME_SIZE_PX,
                VIDEO_FRAME_SIZE_PX,
            )
        } else {
            retriever.getFrameAtTime(0)
        }
    } finally {
        retriever.release()
    }
}.getOrNull()
