package com.wwwescape.deviceinfox.console.ui.home

import android.Manifest
import android.content.ClipData
import android.content.pm.PackageManager
import android.net.Uri
import android.text.format.DateFormat
import android.text.format.DateUtils
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReplyAll
import androidx.compose.material.icons.automirrored.rounded.ScheduleSend
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.filled.Add as AddFilled
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.wwwescape.deviceinfox.R
import com.wwwescape.deviceinfox.console.data.db.MessageDeliveryState
import com.wwwescape.deviceinfox.console.data.asset.AssetPack
import com.wwwescape.deviceinfox.console.data.asset.AssetTier
import com.wwwescape.deviceinfox.console.data.gif.GifResult
import com.wwwescape.deviceinfox.console.data.messaging.AlbumCounts
import com.wwwescape.deviceinfox.console.data.messaging.ConsoleMessage
import com.wwwescape.deviceinfox.console.data.messaging.MessageAttachment
import com.wwwescape.deviceinfox.console.data.messaging.MessageAttachmentKind
import com.wwwescape.deviceinfox.console.data.messaging.MessageLinkPreview
import com.wwwescape.deviceinfox.console.data.messaging.MessagePoll
import com.wwwescape.deviceinfox.console.data.messaging.MessageReaction
import com.wwwescape.deviceinfox.console.data.messaging.ReplyPreview
import com.wwwescape.deviceinfox.console.data.messaging.ReplyPreviewKind
import com.wwwescape.deviceinfox.console.data.presence.PartnerPresence
import com.wwwescape.deviceinfox.console.data.presence.PresenceRepository
import com.wwwescape.deviceinfox.console.data.settings.ChatBackground
import com.wwwescape.deviceinfox.console.ui.components.AppTimePickerDialog
import com.wwwescape.deviceinfox.console.ui.components.ChatBackgroundBackdrop
import com.wwwescape.deviceinfox.console.ui.components.DocumentAttachmentRow
import com.wwwescape.deviceinfox.console.ui.components.SHOW_LOCK_ICON
import com.wwwescape.deviceinfox.console.ui.components.ProfileAvatar
import com.wwwescape.deviceinfox.console.ui.components.ProfilePhotoPreviewDialog
import com.wwwescape.deviceinfox.console.ui.components.SettingsGearIcon
import com.wwwescape.deviceinfox.console.ui.components.MediaPagerDialog
import com.wwwescape.deviceinfox.console.ui.components.MediaViewerChatActions
import com.wwwescape.deviceinfox.console.ui.components.SoftUndoDeleteIcon
import com.wwwescape.deviceinfox.console.ui.components.UndoDeleteIcon
import com.wwwescape.deviceinfox.console.ui.components.annotateLinks
import com.wwwescape.deviceinfox.console.ui.components.PdfPreviewDialog
import com.wwwescape.deviceinfox.console.ui.components.rememberCameraCapture
import com.wwwescape.deviceinfox.console.ui.components.withDate
import com.wwwescape.deviceinfox.console.ui.components.withTime
import com.wwwescape.deviceinfox.console.ui.tour.FeatureTourTarget
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Slightly narrower than IconButton's 48dp default (the height stays 48dp), so the Messages
 * header's four icons leave more room for the partner's name and status. */
private val HeaderActionWidth = 40.dp

/** The header's buttons are equally wide, but the icons drawn in them aren't: the bell, phone and
 * gear nearly fill their 24dp, while the 3-dot menu is only 4dp wide. Centered, that leaves 21dp
 * between bell and phone but 29dp around the dots. These shifts make every visible gap 26dp. */
private val CallActionShift = 5.dp
private val MenuActionShift = 2.dp

internal val REACTION_EMOJIS = listOf("👍", "❤️", "😂", "😮", "😢", "🙏")

/** How close to the top of the list (in item count) triggers `loadOlderMessages()`. */
private const val NEAR_TOP_LOAD_THRESHOLD = 10

/** How many items back from the newest one still counts as "at the bottom" — within this, new
 * messages keep auto-scrolling into view like today; beyond it, the scroll-to-bottom FAB shows
 * instead. A distance rather than [androidx.compose.foundation.lazy.LazyListState.canScrollForward]
 * deliberately: that boolean flips true the instant a message is appended regardless of whether
 * the user actually scrolled (there's simply more content below by definition), so checked right
 * when a new message arrives it would read "not at bottom" almost every time. A small distance
 * tolerates that same one-item wobble harmlessly while still giving a real, non-flickery signal. */
private const val SCROLL_TO_BOTTOM_THRESHOLD = 4

/** How long a message jumped to from the Starred/Pinned screens stays visually highlighted. */
private const val JUMP_HIGHLIGHT_DURATION_MILLIS = 1_500L

/** Coarse enough that re-enabling the online-ping icon after its 15-minute cooldown doesn't need
 * a snappy tick, cheap enough that recomposing the whole top bar on it isn't worth avoiding. */
private const val COOLDOWN_POLL_INTERVAL_MILLIS = 30_000L


/** Shared with [com.wwwescape.deviceinfox.console.ui.tabs.ConsoleTabsScreen]'s bottom nav bar
 * collapse — both must animate with the same duration so the composer panel expanding in and the
 * nav bar collapsing away read as one synchronized motion instead of two independently-timed
 * transitions. */
internal const val COMPOSER_PANEL_ANIMATION_MILLIS = 200

@Composable
private fun rememberNowMillis(): State<Long> = produceState(initialValue = System.currentTimeMillis()) {
    while (true) {
        value = System.currentTimeMillis()
        delay(COOLDOWN_POLL_INTERVAL_MILLIS)
    }
}

/** Fixed "read" receipt blue, deliberately not derived from `MaterialTheme.colorScheme.primary`
 * — this app's static palette (and Material You dynamic color) can land primary/onSurfaceVariant
 * at nearly identical lightness, which was the original delivered-vs-read bug. Two variants
 * because a single fixed hue can't stay legible against both a light-theme-style dark gray tick
 * and a dark-theme-style pale gray tick; [MessageBubble] below picks between them off the
 * *resolved* onSurfaceVariant's own luminance (not `isSystemInDarkTheme()`), so this stays correct
 * under dynamic color, generated color themes, and pure/absolute dark alike. */
internal val MessageReadTick = Color(0xFF34B7F1)
internal val DarkMessageReadTick = Color(0xFF1E3A8A)

/** Signal-style bubble: fully rounded except the outer-bottom corner, which pulls in to a much
 * tighter radius to read as a subtle tail pointing toward the sender's side of the screen. */
internal fun messageBubbleShape(isFromSelf: Boolean): RoundedCornerShape {
    val corner = 20.dp
    val tail = 4.dp
    return if (isFromSelf) {
        RoundedCornerShape(topStart = corner, topEnd = corner, bottomStart = corner, bottomEnd = tail)
    } else {
        RoundedCornerShape(topStart = corner, topEnd = corner, bottomStart = tail, bottomEnd = corner)
    }
}

private enum class MessageContextOverlayKind { MENU, REACTION_PICKER }

/** Identifies the overlay by [messageId] rather than holding a [ConsoleMessage] snapshot directly
 * — [HomeScreen] re-resolves the live message from `uiState.messages` every recomposition
 * (see its own render site), so the overlay's content (star/pin/edit availability, reaction list,
 * etc.) stays live for however long it's open instead of freezing at the moment it was opened. */
private data class MessageContextOverlayTarget(val messageId: String, val kind: MessageContextOverlayKind)

/** One row of the chat list — either an ordinary [MessageBubble] or a [AlbumMessageBubble] grid
 * grouping together every sibling of one multi-select "album" send. See [groupMessagesForDisplay]
 * for how [ConsoleMessage.mediaGroupId] runs get collapsed into [Album]. */
private sealed class ChatListItem {
    data class Single(val message: ConsoleMessage) : ChatListItem()
    data class Album(val messages: List<ConsoleMessage>) : ChatListItem()

    /** The row's `LazyColumn` key. An album's stays the same while its items finish uploading. */
    val key: String
        get() = when (this) {
            is Single -> message.id
            is Album -> "album_${messages.first().mediaGroupId}"
        }

    fun contains(messageId: String): Boolean = when (this) {
        is Single -> message.id == messageId
        is Album -> messages.any { it.id == messageId }
    }

    /** The message whose timestamp/day drives this row's [DateDivider] placement — the first
     * message of the run for an album, matching send order. */
    val anchorMessage: ConsoleMessage
        get() = when (this) {
            is Single -> message
            is Album -> messages.first()
        }
}

/** Collapses 2+ messages sharing a non-null [ConsoleMessage.mediaGroupId] into a single
 * [ChatListItem.Album], in the place of its first one; everything else stays a plain
 * [ChatListItem.Single]. Siblings don't have to be adjacent: an album uploads one item after
 * another, so a message either partner sends meanwhile lands in between, and splitting the album
 * there would also give two rows the same key.
 *
 * Items still waiting to be sent go last. Their local time is from when Send was tapped, which is
 * earlier than the server's time on the ones already sent, so sorting by time alone would shuffle
 * the album as it uploads. */
private fun groupMessagesForDisplay(messages: List<ConsoleMessage>): List<ChatListItem> {
    val albums = messages.filter { it.mediaGroupId != null }.groupBy { it.mediaGroupId }.filterValues { it.size > 1 }
    val placedAlbums = mutableSetOf<String?>()
    return messages.mapNotNull { message ->
        val album = albums[message.mediaGroupId]
        when {
            album == null -> ChatListItem.Single(message)
            placedAlbums.add(message.mediaGroupId) -> ChatListItem.Album(album.sortedBy { !it.isConfirmed })
            else -> null
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onSettingsClick: () -> Unit,
    onStarredMessagesClick: () -> Unit,
    onPinnedMessagesClick: () -> Unit,
    onMediaClick: () -> Unit,
    onInfoClick: (String) -> Unit,
    onCallRoomClick: () -> Unit,
    onLock: () -> Unit,
    modifier: Modifier = Modifier,
    // Reports whether the keyboard, emoji picker, or attach panel currently occupies the
    // "below the composer" slot, so the host (ConsoleTabsScreen) can hide its bottom nav bar
    // out of that space while any of them is open — see ComposerBar's own isExpanded logic.
    onComposerExpandedChanged: (Boolean) -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
) {
    // Gated before any other state is collected below — those LaunchedEffect/DisposableEffect
    // hooks (scroll-triggered pagination, "Here" presence, toast collectors) have nothing
    // meaningful to do yet while the very first sync is still in flight, and an early return here
    // is what keeps the composer/message list from flashing empty before real data lands. See
    // MessageRepository.isInitialSyncing's doc comment for why this never re-fires after the
    // first cold start (reconnect resyncs don't touch it).
    val isInitialSyncing by viewModel.isInitialSyncing.collectAsStateWithLifecycle()
    val isInitialPresenceLoading by viewModel.isInitialPresenceLoading.collectAsStateWithLifecycle()
    val chatBackground by viewModel.chatBackground.collectAsStateWithLifecycle()
    val partnerPhotoPath by viewModel.partnerPhotoPath.collectAsStateWithLifecycle()
    if (isInitialSyncing) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.console_home_loading_label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        return
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isRecording by viewModel.isRecording.collectAsStateWithLifecycle()
    val isReactionEffectBusy by viewModel.isReactionEffectBusy.collectAsStateWithLifecycle()
    val playingVoiceNotePath by viewModel.playingVoiceNotePath.collectAsStateWithLifecycle()
    val activeVoiceNotePath by viewModel.activeVoiceNotePath.collectAsStateWithLifecycle()
    val voiceNoteProgress by viewModel.voiceNoteProgress.collectAsStateWithLifecycle()
    val pendingPollVoteMessageIds by viewModel.pendingPollVoteMessageIds.collectAsStateWithLifecycle()
    val pendingClosePollMessageIds by viewModel.pendingClosePollMessageIds.collectAsStateWithLifecycle()
    val pendingVaultSaveMessageIds by viewModel.pendingVaultSaveMessageIds.collectAsStateWithLifecycle()
    val recentEmojis by viewModel.recentEmojis.collectAsStateWithLifecycle()
    val mediaDraft by viewModel.mediaDraft.collectAsStateWithLifecycle()
    val isLoadingOlderMessages by viewModel.isLoadingOlderMessages.collectAsStateWithLifecycle()
    val onlinePingAvailableAt by viewModel.onlinePingAvailableAtEpochMillis.collectAsStateWithLifecycle()
    val isUpdateAvailable by viewModel.isUpdateAvailable.collectAsStateWithLifecycle()
    val isLiveLocationActive by viewModel.isLiveLocationActive.collectAsStateWithLifecycle()
    val nowMillis by rememberNowMillis()
    val isOnlinePingOnCooldown = onlinePingAvailableAt.let { it != null && nowMillis < it }
    // No point showing the "I'm online" icon at all if the partner's device is already Here/Online
    // in the app — isOnline covers both tiers, since PartnerPresence.isInMessagesScreen ("Here") is
    // only ever set true while isOnline is too (see that class's own doc comment). Hidden, not
    // merely disabled: unlike the cooldown below (where disabling communicates "you already did
    // this, wait"), there's nothing useful conveyed by a greyed-out icon here — the icon's whole
    // premise (the partner isn't already in the app) just doesn't hold, so it shouldn't be shown.
    val isPartnerAlreadyPresent = uiState.partnerPresence?.isOnline == true
    val clipboard = LocalClipboard.current
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val context = LocalContext.current
    var previewMessage by remember { mutableStateOf<ConsoleMessage?>(null) }
    // The album whose list (AlbumListDialog) is open, by the id of the item it was opened from —
    // which the album's mediaGroupId is looked up from live, so the list stays current.
    var openAlbumMessage by remember { mutableStateOf<ConsoleMessage?>(null) }
    // For actions that continue in the chat itself (reply, edit, select…).
    fun closeMediaViewers() {
        previewMessage = null
        openAlbumMessage = null
    }
    var previewDocumentMessage by remember { mutableStateOf<ConsoleMessage?>(null) }
    var pendingDelete by remember { mutableStateOf<PendingMessageDelete?>(null) }
    var showBulkDeleteConfirm by remember { mutableStateOf(false) }
    var showConversationMenu by remember { mutableStateOf(false) }
    var showCreatePollDialog by remember { mutableStateOf(false) }

    // Hoisted out of ComposerBar (which used to own this as purely local state) so the Edit/Reply
    // triggers below — on message bubbles, elsewhere in this tree entirely — can see the current
    // draft/edit-in-progress text before deciding whether starting Edit/Reply would silently
    // discard it. Same TextFieldValue-not-String reasoning ComposerBar's own old declaration had:
    // entering edit mode explicitly places the cursor at the end of the target's body.
    var composerText by remember(uiState.editingMessage?.id) {
        val body = uiState.editingMessage?.body.orEmpty()
        mutableStateOf(TextFieldValue(text = body, selection = TextRange(body.length)))
    }
    // Holds the actual startReply/startEdit call until the user confirms discarding whatever
    // composerText currently holds — see wouldDiscardRealContent's own doc comment for exactly
    // when that's needed. Non-null shows DiscardDraftConfirmationDialog below.
    var pendingDiscardAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    // True when starting Edit/Reply would throw away real, user-authored content that exists
    // nowhere else — a fresh unsent draft, or unsaved changes to an in-progress edit — rather than
    // a blanket "composerText is non-blank" test, which would also (wrongly) warn when switching
    // straight from an *unmodified* edit to a different target, where nothing is actually lost.
    // [resultingEditingMessageId] is whatever uiState.editingMessage?.id will become right after
    // this action: null for Reply (which always clears it), or the tapped message's id for Edit.
    // Deliberately a plain function, called once synchronously inside an onClick — never a
    // reactive check on composerText itself, which would misfire the instant a confirmed discard
    // repopulates composerText with the new edit target's own (non-blank) body.
    fun wouldDiscardRealContent(resultingEditingMessageId: String?): Boolean {
        val editing = uiState.editingMessage
        return when {
            editing == null -> composerText.text.isNotBlank()
            editing.id == resultingEditingMessageId -> false
            else -> composerText.text != editing.body.orEmpty()
        }
    }

    // Text already typed moves into the send preview as the media's message. Text belonging to an
    // edit in progress is something else entirely, so it stays where it is.
    fun takeComposerTextForMedia(): String {
        if (uiState.editingMessage != null) return ""
        val text = composerText.text
        if (text.isNotEmpty()) {
            composerText = TextFieldValue("")
            viewModel.onComposerTextChanged("")
        }
        return text
    }

    fun startAlbumReply(album: List<ConsoleMessage>) {
        if (wouldDiscardRealContent(resultingEditingMessageId = null)) {
            pendingDiscardAction = { viewModel.startAlbumReply(album) }
        } else {
            viewModel.startAlbumReply(album)
        }
    }

    // Reported to onComposerExpandedChanged OR'd together with the composer's own IME/panel
    // state below, rather than forwarding ComposerBar's signal straight through — opening a
    // message's context overlay (see MessageContextOverlayHost) is still an Android Dialog, which
    // steals window focus from the composer and closes the keyboard the same way the old
    // DropdownMenu-based menu/reaction-picker did; the overlay's own full-screen scrim now hides
    // the reflow this used to guard against, but keeping this in place still avoids a visible
    // glitch in the instant right after the overlay is dismissed and the scrim is gone.
    var isComposerImeExpanded by remember { mutableStateOf(false) }
    var messageContextOverlay by remember { mutableStateOf<MessageContextOverlayTarget?>(null) }
    val isAnyMessageOverlayOpen = messageContextOverlay != null
    LaunchedEffect(isComposerImeExpanded, isAnyMessageOverlayOpen) {
        onComposerExpandedChanged(isComposerImeExpanded || isAnyMessageOverlayOpen)
    }
    val isPartnerTyping = uiState.partnerPresence?.isTyping == true

    // +1 for the typing-indicator bubble appended after the last message when isPartnerTyping —
    // keyed on both so the list also scrolls down when the bubble itself appears/disappears, not
    // just when a real message arrives.
    //
    // Counts the list's own rows, not uiState.messages: an album is several messages in one row,
    // and the "loading older" spinner is a row of its own at the top. Every scroll index below has
    // to be in these terms.
    val chatItems = remember(uiState.messages) { groupMessagesForDisplay(uiState.messages) }
    val leadingRowCount = if (isLoadingOlderMessages) 1 else 0
    val itemCount = leadingRowCount + chatItems.size + if (isPartnerTyping) 1 else 0
    // Keyed on the *newest* message's id, not the list size — loadOlderMessages() prepending
    // older history at the top also changes uiState.messages.size, but shouldn't yank the view
    // back down to the bottom the way a real new send/receive should.
    val newestMessageId = uiState.messages.lastOrNull()?.id
    val newestMessageIsFromSelf = uiState.messages.lastOrNull()?.isFromSelf == true
    // An own album's items each get a new id as they finish uploading. That isn't a new message,
    // so it mustn't scroll someone who has moved up meanwhile back down.
    val autoScrollKey = if (newestMessageIsFromSelf) chatItems.lastOrNull()?.key else newestMessageId

    // How many items back from the newest one the user is currently scrolled — read via
    // rememberUpdatedState (not a raw closure capture) so the derivedStateOf below always sees
    // the current itemCount without needing to be torn down and recreated every time it changes;
    // listState itself is stable across recompositions (rememberLazyListState), so capturing it
    // directly here is safe. Distance-based, not LazyListState.canScrollForward — see
    // SCROLL_TO_BOTTOM_THRESHOLD's own doc comment for why.
    val currentItemCount by rememberUpdatedState(itemCount)
    val distanceFromBottomState = remember {
        derivedStateOf {
            val lastVisibleIndex = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: (currentItemCount - 1)
            (currentItemCount - 1 - lastVisibleIndex).coerceAtLeast(0)
        }
    }
    val distanceFromBottom by distanceFromBottomState

    // Auto-scrolls exactly like before when the user is already near the bottom, or the new
    // message is this device's own send (matches WhatsApp — you just hit send, you're clearly at
    // the bottom now even if you'd scrolled up to reread something). Otherwise stays put — the
    // scroll-to-bottom FAB below is what gets the user back down instead.
    //
    // The very first population (cold open) is a special case, handled unconditionally before
    // that distance check ever runs: distanceFromBottom falls back to the layout-measured
    // lastVisibleIndex once the LazyColumn has laid out even one frame, and a fresh listState's
    // default position is index 0 (top) — so for any conversation longer than a screenful, by the
    // time this effect reads distanceFromBottom it already sees "index 0 is on screen, the newest
    // item is far below," which reads as "the user scrolled away" even though they never touched
    // the list. That stranded the view at the very first message ever sent instead of the latest
    // one. A real cold open has no prior scroll position for the user to have preserved, so it
    // always jumps straight to the bottom — no animation, matching every other chat app's cold-open
    // behavior — rather than running through the same "is this near the bottom" gate later updates
    // use.
    var hasScrolledToInitialPosition by remember { mutableStateOf(false) }
    LaunchedEffect(autoScrollKey, isPartnerTyping) {
        if (itemCount == 0) return@LaunchedEffect
        if (!hasScrolledToInitialPosition) {
            hasScrolledToInitialPosition = true
            listState.scrollToItem(itemCount - 1)
            return@LaunchedEffect
        }
        if (newestMessageIsFromSelf || distanceFromBottom <= SCROLL_TO_BOTTOM_THRESHOLD) {
            listState.animateScrollToItem(itemCount - 1)
        }
    }

    // Unread badge — purely local/ephemeral (no unread-count concept exists anywhere in this
    // app's data layer), reset to 0 on FAB tap or once the user scrolls back within the threshold
    // themselves. Keyed on just newestMessageId (not isPartnerTyping) so the typing indicator
    // popping in/out never counts as an unread message. hasHandledFirstMessage skips the initial
    // null->id transition on screen open, which isn't a "new" message arriving.
    var unreadCount by remember { mutableIntStateOf(0) }
    var hasHandledFirstMessage by remember { mutableStateOf(false) }
    LaunchedEffect(newestMessageId) {
        if (newestMessageId == null) return@LaunchedEffect
        if (!hasHandledFirstMessage) {
            hasHandledFirstMessage = true
            return@LaunchedEffect
        }
        if (!newestMessageIsFromSelf && distanceFromBottom > SCROLL_TO_BOTTOM_THRESHOLD) unreadCount++
    }
    LaunchedEffect(Unit) {
        snapshotFlow { distanceFromBottomState.value }.collect { distance ->
            if (distance <= SCROLL_TO_BOTTOM_THRESHOLD) unreadCount = 0
        }
    }
    val showScrollToBottomFab = !uiState.isSearching && !uiState.isSelectionMode && distanceFromBottom > SCROLL_TO_BOTTOM_THRESHOLD

    // Loads another page of history once the user scrolls near the top — skipped while searching,
    // so a user manually scrolling to inspect a match's context doesn't fight the search
    // navigation's own animateScrollToItem calls with an unrelated pagination-triggered scroll.
    LaunchedEffect(listState, uiState.isSearching) {
        if (uiState.isSearching) return@LaunchedEffect
        snapshotFlow { listState.firstVisibleItemIndex }.collect { index ->
            if (index < NEAR_TOP_LOAD_THRESHOLD) viewModel.loadOlderMessages()
        }
    }

    // A tap in the Starred/Pinned messages screens, relayed via MessageJumpRequester ->
    // HomeViewModel.jumpToMessage — see that function's doc comment for why the target might not
    // be in uiState.messages the instant this fires (it can still be paginating in). Also the
    // landing mechanism WhatsApp-style search reuses for each match — see its own LaunchedEffect
    // further down. Re-runs whenever scrollToMessageId changes, which covers both "already loaded,
    // jump immediately" and "ViewModel finished paginating it in while we were still on the other
    // screen."
    val scrollToMessageId by viewModel.scrollToMessageId.collectAsStateWithLifecycle()
    var highlightedMessageId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(scrollToMessageId) {
        val targetId = scrollToMessageId ?: return@LaunchedEffect
        val index = chatItems.indexOfFirst { it.contains(targetId) }
        if (index >= 0) {
            listState.animateScrollToItem(leadingRowCount + index)
            highlightedMessageId = targetId
            delay(JUMP_HIGHLIGHT_DURATION_MILLIS)
            highlightedMessageId = null
        }
        viewModel.consumeScrollRequest()
    }

    // WhatsApp-style search navigation: an index into uiState.searchMatchIds (oldest match at 0,
    // matching uiState.messages' own chronological order), not held in the ViewModel — same
    // "ephemeral, resets on leaving the tab" treatment as highlightedMessageId/unreadCount above,
    // since which match you were on isn't worth surviving a tab switch the way the search query
    // itself (ViewModel-held) is. Reset to the newest match — the last index — every time the
    // match set actually changes (a new query, or messages changing while searching), and jump
    // there immediately via the exact same viewModel.jumpToMessage/scrollToMessageId/highlight
    // pipeline the Starred/Pinned screens already use above; List.equals is structural, so this
    // only re-fires when the match ids themselves change, not on every unrelated uiState emission.
    var currentSearchMatchIndex by remember { mutableIntStateOf(-1) }
    LaunchedEffect(uiState.searchMatchIds) {
        val matches = uiState.searchMatchIds
        currentSearchMatchIndex = matches.lastIndex
        matches.lastOrNull()?.let { viewModel.jumpToMessage(it) }
    }

    val jumpTargetNotFoundMessage = stringResource(R.string.console_home_jump_target_not_found)
    LaunchedEffect(Unit) {
        viewModel.jumpTargetNotFoundEvent.collect {
            Toast.makeText(context, jumpTargetNotFoundMessage, Toast.LENGTH_SHORT).show()
        }
    }

    // The "Here" presence tier — lets the partner see this specific device is looking at the
    // chat right now, not just that the console is open somewhere. DisposableEffect rather than
    // ViewModel init/onCleared: HomeViewModel survives tab switches (ConsoleTabsScreen's
    // saveState/restoreState), so it has no moment of its own that corresponds to "the user just
    // switched onto/off of this tab" — re-entering/leaving composition is that signal instead.
    DisposableEffect(Unit) {
        viewModel.enterMessagesScreen()
        onDispose { viewModel.leaveMessagesScreen() }
    }

    val imageExportedMessage = stringResource(R.string.console_home_image_exported)
    LaunchedEffect(Unit) {
        viewModel.imageExportedEvent.collect {
            Toast.makeText(context, imageExportedMessage, Toast.LENGTH_SHORT).show()
        }
    }

    val vaultSavedMessage = stringResource(R.string.console_home_saved_to_vault_message)
    val vaultAlreadySavedMessage = stringResource(R.string.console_home_already_saved_to_vault_message)
    LaunchedEffect(Unit) {
        viewModel.vaultSaveEvent.collect { saved ->
            Toast.makeText(context, if (saved) vaultSavedMessage else vaultAlreadySavedMessage, Toast.LENGTH_SHORT).show()
        }
    }

    val networkErrorMessage = stringResource(R.string.console_error_network)
    LaunchedEffect(Unit) {
        viewModel.errorEvent.collect { detail ->
            Toast.makeText(context, detail ?: networkErrorMessage, Toast.LENGTH_LONG).show()
        }
    }

    val partnerWipedMessage = stringResource(R.string.console_home_partner_wiped_conversation)
    LaunchedEffect(Unit) {
        viewModel.conversationWipedEvent.collect {
            Toast.makeText(context, partnerWipedMessage, Toast.LENGTH_LONG).show()
        }
    }

    var showPartnerPhoto by remember { mutableStateOf(false) }
    partnerPhotoPath?.takeIf { showPartnerPhoto }?.let { photoPath ->
        ProfilePhotoPreviewDialog(
            name = uiState.partnerDisplayName.orEmpty(),
            photoPath = photoPath,
            onDismiss = { showPartnerPhoto = false },
        )
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            if (uiState.isSelectionMode) {
                TopAppBar(
                    title = { Text(stringResource(R.string.console_home_selection_count, uiState.selectedMessageIds.size)) },
                    navigationIcon = {
                        IconButton(onClick = viewModel::clearSelection) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.console_pin_cancel))
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            val text = uiState.selectedMessages
                                .filter { !it.isDeleted }
                                .mapNotNull { it.body }
                                .joinToString("\n")
                            if (text.isNotBlank()) {
                                coroutineScope.launch {
                                    clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("messages", text)))
                                }
                            }
                            viewModel.clearSelection()
                        }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = stringResource(R.string.console_home_action_copy))
                        }
                        IconButton(onClick = { showBulkDeleteConfirm = true }) {
                            Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.console_home_action_delete_generic))
                        }
                        IconButton(onClick = { viewModel.bulkSetStarred(!uiState.allSelectedAreStarred) }) {
                            Icon(Icons.Rounded.Star, contentDescription = stringResource(R.string.console_home_action_star))
                        }
                        IconButton(onClick = { viewModel.bulkSetPinned(!uiState.allSelectedArePinned) }) {
                            Icon(Icons.Rounded.PushPin, contentDescription = stringResource(R.string.console_home_action_pin))
                        }
                    },
                )
            } else if (uiState.isSearching) {
                val searchFocusRequester = remember { FocusRequester() }
                // Runs once per time this branch enters composition — i.e. exactly when the
                // search field first appears — rather than on every recomposition.
                LaunchedEffect(Unit) { searchFocusRequester.requestFocus() }
                val searchMatches = uiState.searchMatchIds
                TopAppBar(
                    title = {
                        TextField(
                            value = uiState.searchQuery,
                            onValueChange = viewModel::setSearchQuery,
                            placeholder = { Text(stringResource(R.string.console_home_search_hint)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().focusRequester(searchFocusRequester),
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = viewModel::toggleSearch) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.console_pin_cancel))
                        }
                    },
                    actions = {
                        // Position label — "3/12", counting down from the newest match (index 0
                        // shown as "1") to the oldest, matching the order currentSearchMatchIndex
                        // itself steps through. Only shown once there's an actual query, so an
                        // empty search field doesn't show a stray "0/0".
                        if (uiState.searchQuery.isNotBlank()) {
                            Text(
                                text = if (searchMatches.isEmpty()) {
                                    stringResource(R.string.console_home_search_no_matches)
                                } else {
                                    stringResource(
                                        R.string.console_home_search_match_position,
                                        searchMatches.size - currentSearchMatchIndex,
                                        searchMatches.size,
                                    )
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        // Up = older (lower index, matches are oldest-first), Down = newer —
                        // matches WhatsApp's own arrow directions next to its search field.
                        IconButton(
                            onClick = {
                                currentSearchMatchIndex -= 1
                                searchMatches.getOrNull(currentSearchMatchIndex)?.let { viewModel.jumpToMessage(it) }
                            },
                            enabled = currentSearchMatchIndex > 0,
                        ) {
                            Icon(
                                Icons.Rounded.KeyboardArrowUp,
                                contentDescription = stringResource(R.string.console_home_search_previous_match),
                            )
                        }
                        IconButton(
                            onClick = {
                                currentSearchMatchIndex += 1
                                searchMatches.getOrNull(currentSearchMatchIndex)?.let { viewModel.jumpToMessage(it) }
                            },
                            enabled = currentSearchMatchIndex in 0 until searchMatches.lastIndex,
                        ) {
                            Icon(
                                Icons.Rounded.KeyboardArrowDown,
                                contentDescription = stringResource(R.string.console_home_search_next_match),
                            )
                        }
                    },
                )
            } else {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable(onClick = onMediaClick),
                        ) {
                            uiState.partnerDisplayName?.let { name ->
                                ProfileAvatar(
                                    name = name,
                                    photoPath = partnerPhotoPath,
                                    isSelf = false,
                                    // Without a photo there's nothing to preview, so the tap falls
                                    // through to the row's own click like the name does.
                                    modifier = if (partnerPhotoPath != null) {
                                        Modifier.clip(CircleShape).clickable(
                                            onClickLabel = stringResource(R.string.console_profile_photo_view_action),
                                        ) { showPartnerPhoto = true }
                                    } else {
                                        Modifier
                                    },
                                    size = 40.dp,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                            }
                            Column {
                                Text(
                                    text = uiState.partnerDisplayName ?: stringResource(R.string.console_home_title_fallback),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                presenceSubtitle(uiState.partnerPresence, nowMillis, isInitialPresenceLoading)?.let { subtitle ->
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        if (!isPartnerAlreadyPresent) {
                            FeatureTourTarget(
                                tourKey = "online_ping",
                                description = stringResource(R.string.console_home_online_ping_tour_description),
                            ) {
                                IconButton(
                                    onClick = viewModel::sendOnlinePing,
                                    enabled = !isOnlinePingOnCooldown,
                                    modifier = Modifier.width(HeaderActionWidth),
                                ) {
                                    Icon(
                                        Icons.Rounded.NotificationsActive,
                                        contentDescription = stringResource(R.string.console_home_notify_online_action),
                                    )
                                }
                            }
                        }
                        // Never presence-gated: the Call Room decides whether to show "waiting for
                        // partner," the Start row, or a live call (CALLING_PLAN.md §6).
                        FeatureTourTarget(
                            tourKey = "calling",
                            description = stringResource(R.string.console_home_call_tour_description),
                            modifier = Modifier.offset(x = CallActionShift),
                        ) {
                            IconButton(onClick = onCallRoomClick, modifier = Modifier.width(HeaderActionWidth)) {
                                Icon(Icons.Rounded.Call, contentDescription = stringResource(R.string.console_home_call_action))
                            }
                        }
                        if (SHOW_LOCK_ICON) {
                            IconButton(onClick = onLock, modifier = Modifier.width(HeaderActionWidth)) {
                                Icon(Icons.Rounded.Lock, contentDescription = stringResource(R.string.console_home_lock_action))
                            }
                        }
                        Box(modifier = Modifier.offset(x = MenuActionShift)) {
                            IconButton(
                                onClick = { showConversationMenu = true },
                                modifier = Modifier.width(HeaderActionWidth),
                            ) {
                                Icon(
                                    Icons.Rounded.MoreVert,
                                    contentDescription = stringResource(R.string.console_home_conversation_menu_action),
                                )
                            }
                            DropdownMenu(expanded = showConversationMenu, onDismissRequest = { showConversationMenu = false }) {
                                // These live here rather than as icons, to leave room for the
                                // partner's photo and name.
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.console_home_search_action)) },
                                    onClick = { showConversationMenu = false; viewModel.toggleSearch() },
                                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.console_home_pinned_messages_menu_action)) },
                                    onClick = { showConversationMenu = false; onPinnedMessagesClick() },
                                    leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.console_home_starred_messages_menu_action)) },
                                    onClick = { showConversationMenu = false; onStarredMessagesClick() },
                                    leadingIcon = { Icon(Icons.Rounded.Star, contentDescription = null) },
                                )
                            }
                        }
                        IconButton(onClick = onSettingsClick, modifier = Modifier.width(HeaderActionWidth)) {
                            SettingsGearIcon(isLiveLocationActive = isLiveLocationActive, isUpdateAvailable = isUpdateAvailable)
                        }
                    },
                )
            }
        },
        bottomBar = {
            ComposerBar(
                replyTarget = uiState.replyTarget,
                editingMessage = uiState.editingMessage,
                text = composerText,
                onTextValueChange = { composerText = it },
                onCancelReply = viewModel::cancelReply,
                onCancelEdit = viewModel::cancelEdit,
                onSubmit = viewModel::submitComposerText,
                onSchedule = viewModel::scheduleMessage,
                onTextChanged = viewModel::onComposerTextChanged,
                recentEmojis = recentEmojis,
                onEmojiUsed = viewModel::onEmojiUsed,
                onSearchGifs = viewModel::searchGifs,
                onTrendingGifs = viewModel::trendingGifs,
                onGifSelected = viewModel::sendGif,
                partnerIsHere = uiState.partnerPresence?.isInMessagesScreen == true,
                isReactionEffectBusy = isReactionEffectBusy,
                onReactionSelected = viewModel::sendReaction,
                onLoadReactionAssets = viewModel::reactionAssets,
                onLoadStickers = viewModel::stickerAssets,
                onStickerSelected = viewModel::sendSticker,
                onAttachMedia = { uris -> viewModel.startMediaDraft(uris, takeComposerTextForMedia()) },
                onAttachDocument = { uri -> viewModel.startDocumentDraft(uri, takeComposerTextForMedia()) },
                onAttachLocation = viewModel::attachLocation,
                onCreatePoll = { showCreatePollDialog = true },
                onPickerLaunch = viewModel::beginPickerLaunch,
                onPickerResult = viewModel::endPickerLaunch,
                isRecording = isRecording,
                onStartRecording = viewModel::startRecording,
                onStopRecording = viewModel::stopRecordingAndSend,
                onCancelRecording = viewModel::cancelRecording,
                onExpandedChanged = { isComposerImeExpanded = it },
                forceNavigationBarsPadding = isAnyMessageOverlayOpen,
            )
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            ChatBackgroundBackdrop(background = chatBackground, modifier = Modifier.matchParentSize())
            Column(modifier = Modifier.fillMaxSize()) {
                val pinned = uiState.pinnedMessage
                if (pinned != null) {
                    PinnedBanner(pinned, onClick = { viewModel.jumpToMessage(pinned.id) })
                }

                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    if (!uiState.isLoaded) {
                        // First Room emission is a few ms away — render nothing rather than flash
                        // the "no messages yet" text.
                    } else if (uiState.messages.isEmpty() && !isPartnerTyping) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(R.string.console_home_empty_state),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                // Pill like DateDivider so it stays readable over a wallpaper.
                                modifier = if (chatBackground != ChatBackground.None) {
                                    Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                } else {
                                    Modifier
                                },
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (isLoadingOlderMessages) {
                                item(key = "loading_older_messages") {
                                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                    }
                                }
                            }
                            itemsIndexed(
                                chatItems,
                                key = { _, item -> item.key },
                            ) { index, item ->
                                val previousItem = chatItems.getOrNull(index - 1)
                                if (previousItem == null ||
                                    !isSameDay(item.anchorMessage.sentAtEpochMillis, previousItem.anchorMessage.sentAtEpochMillis)
                                ) {
                                    DateDivider(item.anchorMessage.sentAtEpochMillis)
                                }
                                when (item) {
                                    is ChatListItem.Single -> {
                                        val message = item.message
                                        MessageBubble(
                                            message = message,
                                            isSelected = message.id in uiState.selectedMessageIds,
                                            isHighlighted = message.id == highlightedMessageId,
                                            isSelectionMode = uiState.isSelectionMode,
                                            onToggleSelect = { viewModel.toggleSelection(message.id) },
                                            onReply = {
                                                if (wouldDiscardRealContent(resultingEditingMessageId = null)) {
                                                    pendingDiscardAction = { viewModel.startReply(message) }
                                                } else {
                                                    viewModel.startReply(message)
                                                }
                                            },
                                            onReplyPreviewClick = { messageId -> viewModel.jumpToMessage(messageId) },
                                            onImageClick = { previewMessage = message },
                                            onDocumentClick = { previewDocumentMessage = message },
                                            onExportDocument = { attachment, uri -> viewModel.exportDocument(message.id, attachment, uri) },
                                            onSaveDocumentToVault = { attachment -> viewModel.saveDocumentAttachmentToVault(message.id, attachment) },
                                            isSaveToVaultPending = message.id in pendingVaultSaveMessageIds,
                                            onPickerLaunch = viewModel::beginPickerLaunch,
                                            onPickerResult = viewModel::endPickerLaunch,
                                            isPlayingVoiceNote = playingVoiceNotePath != null && playingVoiceNotePath == message.voiceNote?.filePath,
                                            isActiveVoiceNote = activeVoiceNotePath != null && activeVoiceNotePath == message.voiceNote?.filePath,
                                            voiceNoteProgress = voiceNoteProgress,
                                            onPlayVoiceNote = { filePath -> viewModel.togglePlayback(filePath) },
                                            isVotePending = message.id in pendingPollVoteMessageIds,
                                            onVotePoll = { optionIds -> viewModel.votePoll(message, optionIds) },
                                            onClosePoll = { viewModel.closePoll(message) },
                                            isClosePollPending = message.id in pendingClosePollMessageIds,
                                            onOpenMenu = {
                                                messageContextOverlay = MessageContextOverlayTarget(message.id, MessageContextOverlayKind.MENU)
                                            },
                                            onOpenReactionPicker = {
                                                messageContextOverlay = MessageContextOverlayTarget(message.id, MessageContextOverlayKind.REACTION_PICKER)
                                            },
                                            onRemoveMyReaction = {
                                                message.myReaction?.let { emoji -> viewModel.onReactionSelected(message, emoji) }
                                            },
                                            searchHighlightQuery = if (uiState.isSearching) uiState.searchQuery else null,
                                        )
                                    }
                                    is ChatListItem.Album -> {
                                        AlbumMessageBubble(
                                            messages = item.messages,
                                            isSelectionMode = uiState.isSelectionMode,
                                            selectedMessageIds = uiState.selectedMessageIds,
                                            onToggleSelect = { messageId -> viewModel.toggleSelection(messageId) },
                                            highlightedMessageId = highlightedMessageId,
                                            searchHighlightQuery = if (uiState.isSearching) uiState.searchQuery else null,
                                            onReply = { startAlbumReply(item.messages) },
                                            onReplyPreviewClick = { messageId -> viewModel.jumpToMessage(messageId) },
                                            onCellClick = { cellMessage -> openAlbumMessage = cellMessage },
                                            onCellLongClick = { cellMessage ->
                                                messageContextOverlay = MessageContextOverlayTarget(cellMessage.id, MessageContextOverlayKind.MENU)
                                            },
                                        )
                                    }
                                }
                            }
                            if (isPartnerTyping) {
                                item(key = "typing_indicator") {
                                    TypingIndicatorBubble()
                                }
                            }
                        }
                    }

                    ScrollToBottomOverlay(
                        visible = showScrollToBottomFab,
                        unreadCount = unreadCount,
                        onClick = {
                            coroutineScope.launch {
                                if (itemCount > 0) listState.animateScrollToItem(itemCount - 1)
                            }
                            unreadCount = 0
                        },
                        modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                    )
                }
            }
        }

        // Re-resolved from uiState.messages every recomposition (see
        // MessageContextOverlayTarget's own doc comment) rather than carried as a snapshot — if
        // the target message vanishes from the list entirely while this is open (e.g. hidden via
        // a bulk action elsewhere), fall back to dismissing instead of rendering stale/broken data.
        messageContextOverlay?.let { target ->
            val overlayMessage = uiState.messages.firstOrNull { it.id == target.messageId }
            if (overlayMessage == null) {
                LaunchedEffect(target) { messageContextOverlay = null }
            } else {
                val overlayAlbum = overlayMessage.mediaGroupId?.let { groupId ->
                    uiState.messages.filter { it.mediaGroupId == groupId && it.isInteractive && it.isConfirmed }
                }.orEmpty()
                MessageContextOverlayHost(
                    message = overlayMessage,
                    kind = target.kind,
                    contentPadding = innerPadding,
                    onDismiss = { messageContextOverlay = null },
                    onReplyAlbum = if (overlayAlbum.size > 1) {
                        {
                            messageContextOverlay = null
                            closeMediaViewers()
                            startAlbumReply(overlayAlbum)
                        }
                    } else {
                        null
                    },
                    onReply = {
                        messageContextOverlay = null
                        closeMediaViewers()
                        if (wouldDiscardRealContent(resultingEditingMessageId = null)) {
                            pendingDiscardAction = { viewModel.startReply(overlayMessage) }
                        } else {
                            viewModel.startReply(overlayMessage)
                        }
                    },
                    onEdit = {
                        messageContextOverlay = null
                        closeMediaViewers()
                        if (wouldDiscardRealContent(resultingEditingMessageId = overlayMessage.id)) {
                            pendingDiscardAction = { viewModel.startEdit(overlayMessage) }
                        } else {
                            viewModel.startEdit(overlayMessage)
                        }
                    },
                    onDelete = {
                        messageContextOverlay = null
                        pendingDelete = PendingMessageDelete(overlayMessage, DeleteMessageMode.DELETE_FOR_EVERYONE)
                    },
                    onInfo = { messageContextOverlay = null; closeMediaViewers(); onInfoClick(overlayMessage.id) },
                    onToggleStar = { messageContextOverlay = null; viewModel.toggleStar(overlayMessage) },
                    onTogglePin = { messageContextOverlay = null; viewModel.togglePin(overlayMessage) },
                    onCopy = {
                        messageContextOverlay = null
                        overlayMessage.body?.let { body ->
                            coroutineScope.launch {
                                clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("message", body)))
                            }
                        }
                    },
                    onHideForMe = {
                        messageContextOverlay = null
                        pendingDelete = PendingMessageDelete(overlayMessage, DeleteMessageMode.HIDE_FOR_ME)
                    },
                    onSelect = { messageContextOverlay = null; closeMediaViewers(); viewModel.enterSelection(overlayMessage.id) },
                    onRetrySend = { messageContextOverlay = null; viewModel.retrySendMessage(overlayMessage) },
                    onUndoDelete = { messageContextOverlay = null; viewModel.undoDelete(overlayMessage) },
                    onSoftRestore = { messageContextOverlay = null; viewModel.softRestore(overlayMessage) },
                    onReact = { emoji -> messageContextOverlay = null; viewModel.onReactionSelected(overlayMessage, emoji) },
                    recentEmojis = recentEmojis,
                    onEmojiUsed = viewModel::onEmojiUsed,
                )
            }
        }

        // Full-screen Reactions-tab effects (Fireworks/floating emoji) — a sibling overlay in this
        // same Scaffold content slot, same convention as messageContextOverlay just above.
        ReactionEffectOverlay(
            effects = viewModel.incomingReactions,
            onEffectFinished = viewModel::onReactionEffectFinished,
            modifier = Modifier.fillMaxSize(),
        )
    }

    mediaDraft?.let { draft ->
        MediaSendPreviewDialog(
            draft = draft,
            onTextChange = viewModel::setMediaDraftText,
            onTogglePerItemText = viewModel::toggleMediaDraftPerItemText,
            onAddItems = viewModel::addToMediaDraft,
            onRemoveItem = viewModel::removeFromMediaDraft,
            loadDocumentName = viewModel::documentName,
            onPickerLaunch = viewModel::beginPickerLaunch,
            onPickerResult = viewModel::endPickerLaunch,
            onCancel = {
                val text = viewModel.cancelMediaDraft()
                if (text.isNotEmpty() && uiState.editingMessage == null) {
                    composerText = TextFieldValue(text = text, selection = TextRange(text.length))
                    viewModel.onComposerTextChanged(text)
                }
            },
            onSend = viewModel::sendMediaDraft,
        )
    }

    openAlbumMessage?.let { opened ->
        val album = uiState.messages.filter { it.mediaGroupId == opened.mediaGroupId && !it.isDeleted }
        if (album.isEmpty()) {
            LaunchedEffect(opened) { openAlbumMessage = null }
        } else {
            AlbumListDialog(
                messages = album,
                initialMessageId = opened.id,
                partnerDisplayName = uiState.partnerDisplayName,
                onDismiss = { openAlbumMessage = null },
                onItemClick = { previewMessage = it },
                onItemLongClick = { messageContextOverlay = MessageContextOverlayTarget(it.id, MessageContextOverlayKind.MENU) },
                onRemoveMyReaction = { message -> message.myReaction?.let { emoji -> viewModel.onReactionSelected(message, emoji) } },
                onReplyAlbum = {
                    openAlbumMessage = null
                    startAlbumReply(album)
                },
            )
        }
    }

    previewMessage?.let { message ->
        MediaPagerDialog(
            // Confines the swipeable pager to just this album's siblings when the tapped cell came
            // from a grouped AlbumMessageBubble — every ungrouped message (the whole conversation
            // before this feature, and every non-grouped message after it) keeps today's exact
            // whole-conversation pager.
            messages = message.mediaGroupId?.let { groupId ->
                uiState.messages.filter { it.mediaGroupId == groupId }
            } ?: uiState.messages,
            initialMessageId = message.id,
            onDismiss = { previewMessage = null },
            onExportImage = { attachment, uri -> viewModel.exportImage(attachment, uri) },
            onExportVideo = { messageId, attachment, uri -> viewModel.exportVideo(messageId, attachment, uri) },
            onPickerLaunch = viewModel::beginPickerLaunch,
            onPickerResult = viewModel::endPickerLaunch,
            ensureVideoDownloaded = { messageId, attachment -> viewModel.ensureVideoDownloaded(messageId, attachment) },
            onSaveToVault = { messageId, attachment ->
                if (attachment.kind == MessageAttachmentKind.VIDEO) {
                    viewModel.saveVideoAttachmentToVault(messageId, attachment)
                } else {
                    viewModel.saveAttachmentToVault(messageId, attachment)
                }
            },
            pendingVaultSaveMessageIds = pendingVaultSaveMessageIds,
            chatActions = MediaViewerChatActions(
                reactionEmojis = REACTION_EMOJIS,
                onReply = { target, text ->
                    closeMediaViewers()
                    viewModel.sendReply(target, text)
                },
                onReact = viewModel::onReactionSelected,
            ),
        )
    }

    previewDocumentMessage?.let { message ->
        message.attachment?.let { attachment ->
            PdfPreviewDialog(
                parentId = message.id,
                attachment = attachment,
                onDismiss = { previewDocumentMessage = null },
                onExport = { att, uri -> viewModel.exportDocument(message.id, att, uri) },
                onPickerLaunch = viewModel::beginPickerLaunch,
                onPickerResult = viewModel::endPickerLaunch,
                ensureDownloaded = { viewModel.ensureDocumentDownloaded(message.id, attachment) },
                onSaveToVault = { viewModel.saveDocumentAttachmentToVault(message.id, attachment) },
                isSaveToVaultPending = message.id in pendingVaultSaveMessageIds,
            )
        }
    }

    pendingDelete?.let { pending ->
        DeleteMessageConfirmationDialog(
            mode = pending.mode,
            onConfirm = {
                when (pending.mode) {
                    DeleteMessageMode.HIDE_FOR_ME -> viewModel.hideForMe(pending.message)
                    DeleteMessageMode.DELETE_FOR_EVERYONE -> viewModel.deleteMessage(pending.message)
                }
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }

    pendingDiscardAction?.let { action ->
        DiscardDraftConfirmationDialog(
            onConfirm = {
                pendingDiscardAction = null
                action()
            },
            onDismiss = { pendingDiscardAction = null },
        )
    }

    if (showBulkDeleteConfirm) {
        BulkDeleteConfirmationDialog(
            count = uiState.selectedMessageIds.size,
            onDeleteForMe = {
                viewModel.bulkDeleteForMe()
                showBulkDeleteConfirm = false
            },
            onDeleteForEveryone = if (uiState.canBulkDeleteForEveryone) {
                {
                    viewModel.bulkDeleteForEveryone()
                    showBulkDeleteConfirm = false
                }
            } else {
                null
            },
            onDismiss = { showBulkDeleteConfirm = false },
        )
    }

    if (showCreatePollDialog) {
        CreatePollDialog(
            onSend = { question, options, allowsMultiple ->
                viewModel.sendPoll(question, options, allowsMultiple)
                showCreatePollDialog = false
            },
            onDismiss = { showCreatePollDialog = false },
        )
    }

    val videoExportedMessage = stringResource(R.string.console_home_video_exported)
    LaunchedEffect(Unit) {
        viewModel.videoExportedEvent.collect {
            Toast.makeText(context, videoExportedMessage, Toast.LENGTH_SHORT).show()
        }
    }

    val documentExportedMessage = stringResource(R.string.console_home_document_exported)
    LaunchedEffect(Unit) {
        viewModel.documentExportedEvent.collect {
            Toast.makeText(context, documentExportedMessage, Toast.LENGTH_SHORT).show()
        }
    }

    val messageScheduledMessage = stringResource(R.string.console_home_message_scheduled_toast)
    LaunchedEffect(Unit) {
        viewModel.messageScheduledEvent.collect {
            Toast.makeText(context, messageScheduledMessage, Toast.LENGTH_SHORT).show()
        }
    }
}

/** Wraps [ScrollToBottomFab] in its own [AnimatedVisibility] — pulled out into its own
 * non-scoped `@Composable` rather than called directly inside the message area's nested
 * `Column { Box { ... } }`, where `AnimatedVisibility` otherwise resolves ambiguously between the
 * outer `ColumnScope` and inner `BoxScope` overloads (a real compile error, not just a style
 * preference — Kotlin can't pick one implicit receiver over the other there). A fresh function
 * boundary has no implicit receiver of its own, so the call inside resolves to the plain
 * unscoped overload cleanly. */
@Composable
private fun ScrollToBottomOverlay(visible: Boolean, unreadCount: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200)) + scaleIn(tween(200)),
        exit = fadeOut(tween(200)) + scaleOut(tween(200)),
        modifier = modifier,
    ) {
        ScrollToBottomFab(unreadCount = unreadCount, onClick = onClick)
    }
}

/** WhatsApp/Signal-style scroll-to-bottom affordance, only shown once the user has scrolled more
 * than [SCROLL_TO_BOTTOM_THRESHOLD] messages away from the newest one. [unreadCount] reuses the
 * same [BadgedBox]/[Badge] pattern [SettingsGearIcon] already establishes elsewhere in this app —
 * [Badge]'s own default colors (error container background, white-ish content) already render as
 * a red badge with white text in this app's palette, no custom colors needed. */
@Composable
private fun ScrollToBottomFab(unreadCount: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    BadgedBox(
        badge = {
            if (unreadCount > 0) {
                Badge { Text(unreadCount.toString()) }
            }
        },
        modifier = modifier,
    ) {
        SmallFloatingActionButton(onClick = onClick) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = stringResource(R.string.console_home_scroll_to_bottom_action),
            )
        }
    }
}

/** Here > Online > Last seen > Loading… — deliberately not including [PartnerPresence.isTyping]:
 * that only drives [TypingIndicatorBubble] in the message list now, which already says the same
 * thing (a message is actively landing) more concretely than a text subtitle would, so showing
 * "Typing…" up here too would just be the same fact twice. Null when there's genuinely nothing to
 * show (unpaired, or paired-but-confirmed-offline-with-no-last-seen-ever); "Loading…" instead
 * whenever that exact same shape is still just the unresolved connection-window default — see
 * [PresenceRepository.isInitialPresenceLoading]'s doc comment for why those two cases need
 * [isInitialLoading] to tell apart at all, and `HomeViewModel.isInitialSyncing`'s own doc comment
 * for the precedent this mirrors. */
@Composable
private fun presenceSubtitle(presence: PartnerPresence?, nowMillis: Long, isInitialLoading: Boolean): String? {
    if (presence == null) return null
    return when {
        presence.isInMessagesScreen -> stringResource(R.string.console_home_here_label)
        presence.isOnline -> stringResource(R.string.console_home_online_label)
        presence.lastSeenEpochMillis != null -> lastSeenLabel(presence.lastSeenEpochMillis, nowMillis)
        isInitialLoading -> stringResource(R.string.console_home_loading_label)
        else -> null
    }
}

/** "Last seen today at HH:MM" / "yesterday at HH:MM" / "Tuesday at HH:MM" / a locale-formatted
 * date beyond that — same day-bucket boundaries as [dateDividerLabel], and the same WhatsApp
 * convention this app already follows there, rather than always showing a bare time-of-day
 * (misleading once it's more than a few hours stale — "Last seen 3:45 PM" reads as "earlier
 * today" even when it was actually last week). [now] is threaded in from [rememberNowMillis]
 * rather than read directly via `System.currentTimeMillis()` — this is a plain (non-reactive)
 * `@Composable`, so reading the clock internally would freeze the bucket (today/yesterday/
 * weekday/date) at whatever it was on the last *unrelated* recomposition, e.g. never actually
 * flipping "today" to "yesterday" right after midnight without some other state change forcing a
 * redraw first. */
@Composable
private fun lastSeenLabel(epochMillis: Long, now: Long): String {
    val context = LocalContext.current
    val time = DateFormat.getTimeFormat(context).format(Date(epochMillis))
    return when {
        isSameDay(epochMillis, now) -> stringResource(R.string.console_home_last_seen_today, time)
        isSameDay(epochMillis, now - DateUtils.DAY_IN_MILLIS) -> stringResource(R.string.console_home_last_seen_yesterday, time)
        now - epochMillis < 6 * DateUtils.DAY_IN_MILLIS -> stringResource(
            R.string.console_home_last_seen_weekday,
            DateFormat.format("EEEE", Date(epochMillis)).toString(),
            time,
        )
        else -> stringResource(R.string.console_home_last_seen_date, DateFormat.getDateFormat(context).format(Date(epochMillis)))
    }
}

/** Appended as the last item in the message list while the partner is typing — same bubble
 * shape/color as an incoming [MessageBubble] (left-aligned, [messageBubbleShape] with
 * `isFromSelf = false`), so it reads as "a message is about to land here" the way WhatsApp/
 * Signal/iMessage's typing bubbles do, rather than just the plain text subtitle already shown in
 * the top bar (see [presenceSubtitle]) — this is the "in the message window" version of that same
 * state. Three dots pulse in a staggered loop via [rememberInfiniteTransition]. */
@Composable
private fun TypingIndicatorBubble() {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .clip(messageBubbleShape(isFromSelf = false))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            val transition = rememberInfiniteTransition(label = "typingIndicator")
            repeat(3) { index ->
                val scale by transition.animateFloat(
                    initialValue = 0.4f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 600, delayMillis = index * 160, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse,
                    ),
                    label = "typingDot$index",
                )
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            alpha = 0.4f + 0.6f * scale
                        }
                        .background(MaterialTheme.colorScheme.onSurfaceVariant, CircleShape),
                )
            }
        }
    }
}

@Composable
private fun PinnedBanner(message: ConsoleMessage, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.PushPin,
            contentDescription = stringResource(R.string.console_home_pinned_label),
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.height(16.dp),
        )
        Text(
            text = message.body ?: stringResource(R.string.console_home_pinned_label),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

/** WhatsApp-style swipe-to-reply: dragging right reveals a reply icon behind the bubble and slides
 * the bubble away from it (the caller applies the offset handed to [content]); releasing far
 * enough fires [onReply], any other release springs back. Disabled during selection mode, where a
 * tap toggles selection instead. */
@Composable
private fun SwipeToReplyBox(
    enabled: Boolean,
    onReply: () -> Unit,
    content: @Composable BoxScope.(swipeOffset: () -> IntOffset) -> Unit,
) {
    val currentOnReply by rememberUpdatedState(onReply)
    val swipeCoroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val maxSwipePx = remember(density) { with(density) { 56.dp.toPx() } }
    val replyTriggerPx = remember(density) { with(density) { 36.dp.toPx() } }
    val swipeOffset = remember { Animatable(0f) }
    Box(
        modifier = Modifier.pointerInput(enabled) {
            if (!enabled) return@pointerInput
            detectHorizontalDragGestures(
                onDragEnd = {
                    val shouldReply = swipeOffset.value >= replyTriggerPx
                    swipeCoroutineScope.launch { swipeOffset.animateTo(0f, spring()) }
                    if (shouldReply) currentOnReply()
                },
                onDragCancel = {
                    swipeCoroutineScope.launch { swipeOffset.animateTo(0f, spring()) }
                },
            ) { change, dragAmount ->
                change.consume()
                swipeCoroutineScope.launch {
                    swipeOffset.snapTo((swipeOffset.value + dragAmount).coerceIn(0f, maxSwipePx))
                }
            }
        },
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ReplyAll,
            contentDescription = stringResource(R.string.console_home_action_reply),
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(20.dp)
                .graphicsLayer { alpha = (swipeOffset.value / replyTriggerPx).coerceIn(0f, 1f) },
        )
        content { IntOffset(swipeOffset.value.roundToInt(), 0) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageBubble(
    message: ConsoleMessage,
    isSelected: Boolean,
    isHighlighted: Boolean,
    isSelectionMode: Boolean,
    onToggleSelect: () -> Unit,
    onReply: () -> Unit,
    onReplyPreviewClick: (String) -> Unit,
    onImageClick: (MessageAttachment) -> Unit,
    onDocumentClick: (MessageAttachment) -> Unit,
    onExportDocument: (MessageAttachment, Uri) -> Unit,
    onSaveDocumentToVault: (MessageAttachment) -> Unit,
    isSaveToVaultPending: Boolean,
    onPickerLaunch: () -> Unit,
    onPickerResult: () -> Unit,
    isPlayingVoiceNote: Boolean,
    isActiveVoiceNote: Boolean,
    voiceNoteProgress: Float,
    onPlayVoiceNote: (String) -> Unit,
    isVotePending: Boolean,
    onVotePoll: (List<String>) -> Unit,
    onClosePoll: () -> Unit,
    isClosePollPending: Boolean,
    onOpenMenu: () -> Unit,
    onOpenReactionPicker: () -> Unit,
    onRemoveMyReaction: () -> Unit,
    searchHighlightQuery: String? = null,
) {
    val targetBubbleColor = when {
        isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        // Same tint/alpha as isSelected — both mean "this bubble is what you should be looking
        // at right now," just from a different trigger (multi-select vs. a Starred/Pinned jump).
        isHighlighted -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        message.isFromSelf -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    // Animated rather than a bare val: isHighlighted flips back to false ~1.5s after a jump lands
    // (see JUMP_HIGHLIGHT_DURATION_MILLIS), and an instant snap back to the normal bubble color
    // read as a glitch rather than a highlight fading out.
    val bubbleColor by animateColorAsState(targetValue = targetBubbleColor, animationSpec = tween(400), label = "bubbleColor")

    // Extra bottom padding only when a reaction pill is actually hooked onto this bubble's bottom
    // corner (see MessageReactionPills) — it hangs partway below the Card's own bottom edge, and
    // the LazyColumn's own inter-item spacing (6.dp) alone isn't enough room for it not to
    // overlap the next message.
    val bottomPaddingForReactions = if (message.reactions.isNotEmpty()) 12.dp else 0.dp
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = bottomPaddingForReactions)) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isFromSelf) Arrangement.End else Arrangement.Start,
    ) {
        // SENDING is excluded — the row is still keyed by a local, client-only pendingId at that
        // point (see MessageRepository.sendText), and there's nothing to act on yet, it's still
        // in flight. SENT and DELIVERED both mean the real server-assigned message exists, so
        // both (not just the fleeting SENT window) need the full menu available. FAILED also
        // shows the button now, but MessageContextMenuItems renders only "Retry send" for it —
        // every other item there still targets a server id this message was never assigned.
        // A tombstone only gets the button when it has an Undo to offer (see
        // MessageContextMenuItems) — a partner's "Delete for both" has nothing at all.
        val showMenuButton = !isSelectionMode && when {
            message.isDeleted -> message.canUndoHide || message.canUndoDeleteForEveryone
            message.isFromSelf -> message.deliveryState != MessageDeliveryState.SENDING
            else -> true
        }
        if (showMenuButton && message.isFromSelf) {
            MessageMenuButton(onOpenMenu)
        }
        // Swipe-to-reply bypasses the 3-dot menu's own reply gate entirely — needs the same
        // exclusion (tombstones and soft-restored messages, see the menu's Reply item comment) or
        // it'd fire the same 404-on-a-deleted-message call.
        SwipeToReplyBox(enabled = !isSelectionMode && message.isInteractive, onReply = onReply) { swipeOffset ->
            Card(
                shape = messageBubbleShape(message.isFromSelf),
                colors = CardDefaults.cardColors(containerColor = bubbleColor),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier
                    .widthIn(max = 280.dp)
                    .offset { swipeOffset() }
                    .graphicsLayer(alpha = if (message.deliveryState == MessageDeliveryState.SENDING) 0.6f else 1f)
                    .combinedClickable(
                        onClick = {
                            when {
                                isSelectionMode -> onToggleSelect()
                                // A tombstone keeps its attachment row (for Undo) — never open it.
                                message.isDeleted -> Unit
                                message.attachment?.kind == MessageAttachmentKind.DOCUMENT -> message.attachment?.let(onDocumentClick)
                                else -> message.attachment?.let(onImageClick)
                            }
                        },
                        onLongClick = {
                            if (!isSelectionMode && message.isInteractive && message.deliveryState != MessageDeliveryState.FAILED) {
                                onOpenReactionPicker()
                            }
                        },
                    ),
            ) {
                MessageBubbleContent(
                    message = message,
                    isPlayingVoiceNote = isPlayingVoiceNote,
                    isActiveVoiceNote = isActiveVoiceNote,
                    voiceNoteProgress = voiceNoteProgress,
                    onPlayVoiceNote = onPlayVoiceNote,
                    isVotePending = isVotePending,
                    onVotePoll = onVotePoll,
                    onClosePoll = onClosePoll,
                    isClosePollPending = isClosePollPending,
                    onReplyPreviewClick = onReplyPreviewClick,
                    onExportDocument = onExportDocument,
                    onSaveDocumentToVault = onSaveDocumentToVault,
                    isSaveToVaultPending = isSaveToVaultPending,
                    onPickerLaunch = onPickerLaunch,
                    onPickerResult = onPickerResult,
                    searchHighlightQuery = searchHighlightQuery,
                )
            }
            MessageReactionPills(
                reactions = message.reactions,
                onTapMine = onRemoveMyReaction,
                modifier = Modifier.align(Alignment.BottomStart).offset(x = 8.dp, y = 10.dp),
            )
        }
        if (showMenuButton && !message.isFromSelf) {
            MessageMenuButton(onOpenMenu)
        }
    }
    if (message.deliveryState == MessageDeliveryState.FAILED) {
        Text(
            text = stringResource(R.string.console_home_message_not_sent),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth().padding(end = 12.dp, top = 2.dp),
        )
    }
    }
}

/** The "[X]" placeholder for a quoted message with no text of its own. */
private fun replyPreviewKindStringRes(kind: ReplyPreviewKind?): Int = when (kind) {
    ReplyPreviewKind.POLL -> R.string.console_home_reply_preview_poll
    ReplyPreviewKind.LOCATION -> R.string.console_home_reply_preview_location
    ReplyPreviewKind.DOCUMENT -> R.string.console_home_reply_preview_document
    ReplyPreviewKind.MEDIA, null -> R.string.console_home_reply_preview_media
}

/** "3 photos", "1 video" or "8 photos, 1 video". */
@Composable
internal fun albumLabel(counts: AlbumCounts): String {
    val photos = pluralStringResource(R.plurals.console_home_album_photos, counts.photos, counts.photos)
    val videos = pluralStringResource(R.plurals.console_home_album_videos, counts.videos, counts.videos)
    return when {
        counts.videos == 0 -> photos
        counts.photos == 0 -> videos
        else -> stringResource(R.string.console_home_album_photos_and_videos, photos, videos)
    }
}

/** One line describing a quoted message — shared by the quote inside a bubble and the composer's
 * reply/edit strip, so the two never drift apart. A photo/video/document shows its own text when
 * it has one; a poll always shows its label, since its question is in [body] too. */
@Composable
private fun quotedMessageText(body: String?, kind: ReplyPreviewKind?, album: AlbumCounts?): String = when {
    album != null -> albumLabel(album)
    kind == ReplyPreviewKind.POLL || kind == ReplyPreviewKind.LOCATION -> stringResource(replyPreviewKindStringRes(kind))
    !body.isNullOrBlank() -> body
    kind != null -> stringResource(replyPreviewKindStringRes(kind))
    else -> ""
}

@Composable
private fun ReplyPreviewRow(reply: ReplyPreview, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ReplyAll,
            contentDescription = null,
            modifier = Modifier.height(14.dp),
        )
        Text(
            text = if (reply.isDeleted) {
                stringResource(R.string.console_home_deleted_message)
            } else {
                quotedMessageText(reply.bodyPreview, reply.kind, reply.album)
            },
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 4.dp),
        )
    }
}

/** Mirrors how [com.wwwescape.deviceinfox.console.data.messaging.MessageRepository]'s own
 * `toConsoleMessage` derives a replied-to message's [ReplyPreviewKind] from its Room relations —
 * this is the live-message equivalent, used where a full [ConsoleMessage] is already on hand
 * (the composer's reply/edit preview strip) rather than the lighter [ReplyPreview] projection. */
private fun ConsoleMessage.toReplyPreviewKind(): ReplyPreviewKind? = when {
    poll != null -> ReplyPreviewKind.POLL
    location != null -> ReplyPreviewKind.LOCATION
    attachment?.kind == MessageAttachmentKind.DOCUMENT -> ReplyPreviewKind.DOCUMENT
    attachment != null || voiceNote != null -> ReplyPreviewKind.MEDIA
    else -> null
}

/** The bubble's actual visual content (reply preview, attachment, voice note, body text, link
 * preview, poll, footer/ticks) — split out of [MessageBubble] so [MessageContextOverlayHost] can
 * render an accurate duplicate of the tapped bubble without re-implementing this ~150-line block.
 * The overlay calls this with no-op interaction callbacks (see its own call site) — it's a visual
 * snapshot, not a second live copy of the real bubble; any embedded control (voice-note play, poll
 * vote) that's still technically tappable there just does nothing, matching how WhatsApp's own
 * long-press preview bubble behaves. Reactions render as their own hooked pill row *outside* this
 * content, not inside it — see [MessageReactionPills]'s own doc comment for why. */
@Composable
private fun MessageBubbleContent(
    message: ConsoleMessage,
    isPlayingVoiceNote: Boolean,
    isActiveVoiceNote: Boolean,
    voiceNoteProgress: Float,
    onPlayVoiceNote: (String) -> Unit,
    isVotePending: Boolean,
    onVotePoll: (List<String>) -> Unit,
    onClosePoll: () -> Unit,
    isClosePollPending: Boolean,
    onReplyPreviewClick: (String) -> Unit,
    onExportDocument: (MessageAttachment, Uri) -> Unit,
    onSaveDocumentToVault: (MessageAttachment) -> Unit,
    isSaveToVaultPending: Boolean,
    onPickerLaunch: () -> Unit,
    onPickerResult: () -> Unit,
    searchHighlightQuery: String? = null,
) {
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
        message.replyPreview?.let { reply ->
            ReplyPreviewRow(reply, onClick = { onReplyPreviewClick(reply.messageId) })
            Spacer(modifier = Modifier.height(4.dp))
        }

        if (!message.isDeleted) {
            message.attachment?.let { attachment ->
                if (attachment.kind == MessageAttachmentKind.DOCUMENT) {
                    DocumentAttachmentRow(
                        attachment = attachment,
                        onExport = onExportDocument,
                        onPickerLaunch = onPickerLaunch,
                        onPickerResult = onPickerResult,
                        onSaveToVault = onSaveDocumentToVault,
                        isSaveToVaultPending = isSaveToVaultPending,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                } else {
                    AttachmentThumbnail(attachment = attachment)
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
            message.voiceNote?.let { voiceNote ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 2.dp),
                ) {
                    // Ring mirrors TonePreviewButton's own shape (MessagesSettingsScreen.kt) —
                    // CircularProgressIndicator's track is always drawn as a full circle
                    // regardless of progress, doubling as a faint idle outline for free; only the
                    // colored arc needs isActiveVoiceNote to gate it to nonzero.
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(40.dp)) {
                        CircularProgressIndicator(
                            progress = { if (isActiveVoiceNote) voiceNoteProgress else 0f },
                            modifier = Modifier.matchParentSize(),
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.dp,
                            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                            strokeCap = StrokeCap.Round,
                        )
                        IconButton(
                            onClick = { onPlayVoiceNote(voiceNote.filePath) },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                imageVector = if (isPlayingVoiceNote) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(
                                    if (isPlayingVoiceNote) {
                                        R.string.console_home_pause_voice_note_action
                                    } else {
                                        R.string.console_home_play_voice_note_action
                                    },
                                ),
                            )
                        }
                    }
                    // Shows elapsed/total while playing or paused (isActiveVoiceNote covers both —
                    // see VoicePlayer.activeFilePath's own doc comment), reverting to total-only
                    // the instant playback stops/finishes/switches to another note, per the
                    // TODOS.md writeup this was built from.
                    Text(
                        text = if (isActiveVoiceNote) {
                            "${formatDuration((voiceNoteProgress * voiceNote.durationMillis).toLong())}/${formatDuration(voiceNote.durationMillis)}"
                        } else {
                            formatDuration(voiceNote.durationMillis)
                        },
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
            }
            message.location?.let { location ->
                val context = LocalContext.current
                LocationBubbleContent(
                    location = location,
                    onClick = {
                        val uri = android.net.Uri.parse(
                            "geo:${location.lat},${location.lng}?q=${location.lat},${location.lng}",
                        )
                        context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, uri))
                    },
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
        }

        if (message.isDeleted) {
            Text(
                text = stringResource(R.string.console_home_deleted_message),
                style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            message.body?.let { body ->
                Text(
                    text = annotateLinks(
                        body,
                        highlightQuery = searchHighlightQuery,
                        highlightColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            message.linkPreview?.let { preview ->
                Spacer(modifier = Modifier.height(4.dp))
                LinkPreviewCard(preview)
            }
            message.poll?.let { poll ->
                // A SENDING/FAILED poll only exists locally — its option ids are placeholders the
                // server has never seen, so voting/closing must wait until it's actually sent.
                // A soft-restored poll is still deleted server-side, so it's read-only too.
                val isLocked = message.deliveryState == MessageDeliveryState.SENDING ||
                    message.deliveryState == MessageDeliveryState.FAILED || !message.isInteractive
                Spacer(modifier = Modifier.height(6.dp))
                PollOptionsList(
                    poll = poll,
                    isFromSelf = message.isFromSelf && !isLocked,
                    isVotePending = isVotePending || isLocked,
                    onVote = onVotePoll,
                    onClose = onClosePoll,
                    isClosePending = isClosePollPending,
                )
            }
        }

        MessageFooterRow(message)
    }
}

/** The pin/star/timestamp/read-tick row every bubble ends with — split out of
 * [MessageBubbleContent] so [AlbumMessageBubble] can show the same footer chrome beneath its grid
 * (fed the group's last message) without duplicating this ~55-line block. Pure extraction: renders
 * identically to before for every existing single-message bubble. */
@Composable
internal fun MessageFooterRow(message: ConsoleMessage, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.padding(top = 2.dp).fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
    ) {
        // A star survives a delete (it's kept for Undo) but isn't shown while deleted.
        if (message.isPinned && message.isInteractive) {
            Icon(
                imageVector = Icons.Rounded.PushPin,
                contentDescription = stringResource(R.string.console_home_action_pin),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.height(12.dp).width(12.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        if (message.isStarred && message.isInteractive) {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = stringResource(R.string.console_home_action_star),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.height(12.dp).width(12.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        val timeText = DateFormat.getTimeFormat(LocalContext.current).format(Date(message.sentAtEpochMillis))
        val label = if (message.editedAtEpochMillis != null) {
            "$timeText · " + stringResource(R.string.console_home_edited_suffix)
        } else {
            timeText
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (message.isSoftRestored) {
            // Shown in place of the ticks: visible here, but still deleted for the partner.
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.Delete,
                contentDescription = stringResource(R.string.console_home_soft_restored_indicator),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.height(14.dp).width(14.dp),
            )
        } else if (message.isFromSelf && !message.isDeleted && message.deliveryState != MessageDeliveryState.FAILED) {
            Spacer(modifier = Modifier.width(4.dp))
            val deliveredTint = MaterialTheme.colorScheme.onSurfaceVariant
            Icon(
                imageVector = when {
                    message.deliveryState == MessageDeliveryState.SENDING -> Icons.Rounded.Schedule
                    message.isRead || message.deliveryState == MessageDeliveryState.DELIVERED -> Icons.Rounded.DoneAll
                    else -> Icons.Rounded.Check
                },
                contentDescription = stringResource(
                    when {
                        message.deliveryState == MessageDeliveryState.SENDING -> R.string.console_home_message_sending
                        message.isRead -> R.string.console_home_read_receipt_read
                        message.deliveryState == MessageDeliveryState.DELIVERED -> R.string.console_home_read_receipt_delivered
                        else -> R.string.console_home_read_receipt_sent
                    },
                ),
                tint = if (message.isRead) {
                    if (deliveredTint.luminance() > 0.5f) DarkMessageReadTick else MessageReadTick
                } else {
                    deliveredTint
                },
                modifier = Modifier.height(14.dp).width(14.dp),
            )
        }
    }
}

/** The single-attachment image/video thumbnail every media bubble shows — split out of
 * [MessageBubbleContent] so [AlbumMessageBubble]'s grid cells can reuse the exact same
 * AsyncImage+play-button treatment.
 *
 * With [size] null (a lone image/video bubble) the frame follows the picture's proportions when
 * it's clearly wide or tall, and stays the classic 200dp square otherwise — see
 * [rememberThumbnailSize]. A non-null [size] forces a square of that size, which is what the album
 * grid cells pass, so albums are unchanged. */
@Composable
private fun AttachmentThumbnail(attachment: MessageAttachment, size: Dp? = null, modifier: Modifier = Modifier) {
    val frame = if (size != null) DpSize(size, size) else rememberThumbnailSize(attachment)
    Box(modifier = modifier.size(frame).clip(RoundedCornerShape(14.dp))) {
        AsyncImage(
            model = attachment.filePath,
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
        )
        if (attachment.kind == MessageAttachmentKind.VIDEO) {
            Icon(
                imageVector = Icons.Rounded.PlayCircle,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.align(Alignment.Center).size(48.dp),
            )
            attachment.durationMillis?.let { durationMillis ->
                Text(
                    text = formatDuration(durationMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                )
            }
        }
    }
}

/** WhatsApp-style multi-attachment "album" bubble — up to 4 [AttachmentThumbnail] cells in a 2x2
 * grid (a "+N" overlay on the last cell when there are more), one per independent sibling
 * [ConsoleMessage] sharing a `mediaGroupId` (see [groupMessagesForDisplay]), with the album's
 * message underneath and the reactions of all its items hooked onto the corner.
 *
 * Swiping replies to the whole album. Everything per-photo (reply/edit/delete/star/pin/copy/hide/
 * select) is reached by long-pressing that one cell, which opens the same
 * [MessageContextOverlayHost] any other message's 3-dot button opens, just targeted at that cell's
 * own message id. Tapping a cell opens [AlbumListDialog], which also shows the text of the items
 * that have their own. The footer (timestamp/ticks) reflects the *last* message in the group,
 * since that best represents "has the whole album been seen." */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlbumMessageBubble(
    messages: List<ConsoleMessage>,
    isSelectionMode: Boolean,
    selectedMessageIds: Set<String>,
    highlightedMessageId: String?,
    searchHighlightQuery: String?,
    onToggleSelect: (String) -> Unit,
    onReply: () -> Unit,
    onReplyPreviewClick: (String) -> Unit,
    onCellClick: (ConsoleMessage) -> Unit,
    onCellLongClick: (ConsoleMessage) -> Unit,
) {
    val anchor = messages.first()
    val visible = messages.take(4)
    val overflowCount = messages.size - visible.size
    val present = messages.filter { !it.isDeleted }
    val withText = present.filter { !it.body.isNullOrBlank() }
    // While searching, the text that matches — it may belong to an item further into the album.
    val textMessage = withText.firstOrNull {
        !searchHighlightQuery.isNullOrBlank() && it.body.orEmpty().contains(searchHighlightQuery, ignoreCase = true)
    } ?: withText.firstOrNull()
    val reactions = present.flatMap { it.reactions }.distinctBy { it.emoji to it.isMine }
    val isHighlighted = highlightedMessageId != null && messages.any { it.id == highlightedMessageId }
    val bubbleColor by animateColorAsState(
        targetValue = when {
            isHighlighted -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            anchor.isFromSelf -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = tween(400),
        label = "albumBubbleColor",
    )
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = if (reactions.isNotEmpty()) 12.dp else 0.dp)) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (anchor.isFromSelf) Arrangement.End else Arrangement.Start,
    ) {
        SwipeToReplyBox(
            enabled = !isSelectionMode && messages.any { it.isInteractive && it.isConfirmed },
            onReply = onReply,
        ) { swipeOffset ->
        Card(
            shape = messageBubbleShape(anchor.isFromSelf),
            colors = CardDefaults.cardColors(containerColor = bubbleColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.widthIn(max = ALBUM_CELL_SIZE * 2 + 26.dp).offset { swipeOffset() },
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                anchor.replyPreview?.let { reply ->
                    ReplyPreviewRow(reply, onClick = { onReplyPreviewClick(reply.messageId) })
                    Spacer(modifier = Modifier.height(4.dp))
                }
                val cellSize = ALBUM_CELL_SIZE
                visible.chunked(2).forEachIndexed { rowIndex, row ->
                    if (rowIndex > 0) Spacer(modifier = Modifier.height(2.dp))
                    Row {
                        row.forEachIndexed { colIndex, cellMessage ->
                            if (colIndex > 0) Spacer(modifier = Modifier.width(2.dp))
                            val cellIndex = rowIndex * 2 + colIndex
                            val isLastVisibleCell = cellIndex == visible.size - 1
                            val isSelected = cellMessage.id in selectedMessageIds
                            Box(
                                modifier = Modifier
                                    .size(cellSize)
                                    .clip(RoundedCornerShape(10.dp))
                                    .combinedClickable(
                                        onClick = {
                                            when {
                                                isSelectionMode -> onToggleSelect(cellMessage.id)
                                                !cellMessage.isDeleted -> onCellClick(cellMessage)
                                            }
                                        },
                                        // Same rule as MessageBubble's 3-dot button: a tombstone
                                        // cell opens the menu only when it has an Undo to offer.
                                        onLongClick = {
                                            val hasMenu = !cellMessage.isDeleted ||
                                                cellMessage.canUndoHide || cellMessage.canUndoDeleteForEveryone
                                            if (!isSelectionMode && hasMenu) onCellLongClick(cellMessage)
                                        },
                                    ),
                            ) {
                                if (!cellMessage.isDeleted) {
                                    cellMessage.attachment?.let { attachment ->
                                        AttachmentThumbnail(attachment = attachment, size = cellSize)
                                    }
                                }
                                if (isLastVisibleCell && overflowCount > 0) {
                                    Box(
                                        modifier = Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.45f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "+$overflowCount",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White,
                                        )
                                    }
                                }
                                if (cellMessage.deliveryState == MessageDeliveryState.FAILED && !cellMessage.isDeleted) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = stringResource(R.string.console_home_message_not_sent),
                                        tint = Color.White,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .background(MaterialTheme.colorScheme.error, CircleShape)
                                            .size(20.dp),
                                    )
                                }
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                textMessage?.body?.let { body ->
                    Text(
                        text = annotateLinks(
                            body,
                            highlightQuery = searchHighlightQuery,
                            highlightColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                // "Edited" belongs to the text shown here, not to whichever item happens to be last.
                MessageFooterRow(messages.last().copy(editedAtEpochMillis = textMessage?.editedAtEpochMillis))
            }
        }
        MessageReactionPills(
            reactions = reactions,
            // Which photo each one is on only shows in the album's list, so that's where it goes.
            onTapMine = {
                if (!isSelectionMode) {
                    present.firstOrNull { it.myReaction != null }?.let(onCellClick)
                }
            },
            modifier = Modifier.align(Alignment.BottomStart).offset(x = 8.dp, y = 10.dp),
        )
        }
    }
    if (messages.any { it.deliveryState == MessageDeliveryState.FAILED }) {
        Text(
            text = stringResource(R.string.console_home_message_not_sent),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth().padding(end = 12.dp, top = 2.dp),
        )
    }
    }
}

private val ALBUM_CELL_SIZE = 98.dp

/** Reactions hooked onto the bubble's bottom-leading (start-side) corner, WhatsApp/Signal-style —
 * always the leading corner regardless of self/partner, per on-device feedback that a trailing
 * placement read wrong. One pill
 * per reactor, never more than 2 (this app hard-caps a reaction at one per partner per message,
 * both server- and client-side, see `MessageReaction`'s own uniqueness constraint), so there's no
 * WhatsApp-style "group several reactors' same emoji into one badge with a count" problem to
 * solve here. Deliberately called as a sibling of the `Card`, not from inside
 * [MessageBubbleContent] — a `Card` clips its own content to its shape, so a pill placed *inside*
 * that content column could never visually overlap the bubble's outline the way this needs to;
 * only rendering it in the same outer `Box` the `Card` itself sits in lets it hang half outside
 * the bubble. Each pill is colored by *who placed it*, not by which side sent the underlying
 * message — a self-authored reaction always gets [MaterialTheme.colorScheme.primaryContainer]
 * (the same color self's own bubbles use), a partner-authored one always gets
 * `surfaceContainerHigh`, matching [MessageReaction.isMine] rather than [ConsoleMessage.isFromSelf].
 * [onTapMine] fires only for the self-authored pill, if present — a one-tap "remove my reaction"
 * shortcut reusing `HomeViewModel.onReactionSelected`'s own toggle-off logic, so undoing a
 * reaction doesn't require reopening the long-press picker just to tap the same emoji again. Pass
 * a no-op when this is rendered read-only, e.g. [MessageContextOverlayHost]'s bubble preview. */
@Composable
internal fun MessageReactionPills(reactions: List<MessageReaction>, onTapMine: () -> Unit, modifier: Modifier = Modifier) {
    if (reactions.isEmpty()) return
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        reactions.forEach { reaction ->
            val containerColor = if (reaction.isMine) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(containerColor)
                    .border(1.dp, MaterialTheme.colorScheme.surface, CircleShape)
                    .then(if (reaction.isMine) Modifier.clickable(onClick = onTapMine) else Modifier)
                    .padding(horizontal = 6.dp, vertical = 3.dp),
            ) {
                Text(text = reaction.emoji, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** WhatsApp/iMessage-style link preview, shown under a text message's body once
 * [ConsoleMessage.linkPreview] arrives (it's fetched server-side, asynchronously, after the
 * message itself already sent — see `MessageRepository.applyRemoteMessage`/the
 * `message.link_preview_ready` WS event, so this card may simply not be here yet on a message
 * that was just sent). Tapping it opens the same link the inline text already does. [imagePath]
 * is a locally-downloaded file (proxied through the server's media pipeline), same as
 * [message.attachment]'s thumbnail — never loaded directly from [preview.url]'s own host. */
@Composable
private fun LinkPreviewCard(preview: MessageLinkPreview, modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
            .clickable { runCatching { uriHandler.openUri(preview.url) } },
    ) {
        preview.imagePath?.let { imagePath ->
            AsyncImage(
                model = imagePath,
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().height(140.dp),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            )
        }
        Column(modifier = Modifier.padding(8.dp)) {
            preview.title?.let { title ->
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            preview.description?.let { description ->
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Text(
                text = runCatching { android.net.Uri.parse(preview.url).host }.getOrNull() ?: preview.url,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/** The question itself already renders via [message.body]'s own normal `Text` right above this
 * (polls never got a separate "title" field — see `MessageRepository.sendPoll`'s doc comment) —
 * this is just the option list + vote UI. Tapping an option while the poll is open reports this
 * device's *complete* new selection via [onVote], not an incremental toggle (matching
 * `PollVoteUpdateDto`'s own shape): for a single-select poll, tapping a different option moves
 * the vote there, tapping the already-selected one retracts it; for multi-select, tapping toggles
 * just that one option within whatever else is already selected. */
@Composable
private fun PollOptionsList(
    poll: MessagePoll,
    isFromSelf: Boolean,
    // Disables every option row while this poll's own vote request is still in flight — see
    // HomeViewModel.votePoll's doc comment for the race this closes: since a vote request always
    // sends the *complete* selection recomputed from whatever's currently displayed, a second tap
    // landing before the first request's response has been applied would recompute from the same
    // stale baseline and race it, with the later response silently winning either way.
    isVotePending: Boolean,
    onVote: (List<String>) -> Unit,
    onClose: () -> Unit,
    isClosePending: Boolean,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        val myCurrentVotes = poll.options.filter { it.votedBySelf }.map { it.id }
        poll.options.forEach { option ->
            val fraction = if (poll.totalVotes > 0) option.voteCount.toFloat() / poll.totalVotes else 0f
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
                    .clickable(enabled = !poll.isClosed && !isVotePending) {
                        val newVotes = when {
                            poll.allowsMultiple && option.votedBySelf -> myCurrentVotes - option.id
                            poll.allowsMultiple -> myCurrentVotes + option.id
                            option.votedBySelf -> emptyList()
                            else -> listOf(option.id)
                        }
                        onVote(newVotes)
                    },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = if (option.votedBySelf) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (option.votedBySelf) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = option.text,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                    )
                    Text(
                        text = option.voteCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 2.dp)) {
            Text(
                text = stringResource(R.string.console_home_poll_vote_count, poll.totalVotes),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            when {
                poll.isClosed -> Text(
                    text = stringResource(R.string.console_home_poll_closed_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                isFromSelf -> TextButton(onClick = onClose, enabled = !isClosePending, contentPadding = PaddingValues(horizontal = 4.dp)) {
                    Text(stringResource(R.string.console_home_poll_close_action), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun MessageMenuButton(onOpenMenu: () -> Unit) {
    IconButton(onClick = onOpenMenu) {
        Icon(
            imageVector = Icons.Rounded.MoreVert,
            contentDescription = stringResource(R.string.console_home_message_options),
            modifier = Modifier.width(18.dp),
        )
    }
}

/** The 3-dot menu's item list — pulled out of the old anchored [DropdownMenu] so
 * [MessageContextOverlayHost] can host it inside its own fixed-position [Surface] instead. Every
 * callback already carries its own dismiss (see that host's call site building them), so items
 * here just invoke the callback directly. */
@Composable
private fun MessageContextMenuItems(
    message: ConsoleMessage,
    onReply: () -> Unit,
    onReplyAlbum: (() -> Unit)?,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onInfo: () -> Unit,
    onToggleStar: () -> Unit,
    onTogglePin: () -> Unit,
    onCopy: () -> Unit,
    onHideForMe: () -> Unit,
    onSelect: () -> Unit,
    onRetrySend: () -> Unit,
    onUndoDelete: () -> Unit,
    onSoftRestore: () -> Unit,
) {
    // Deleted (tombstone) — only Undo items, and only where there's something to undo:
    //  - any "Delete for me" (own or partner's): Undo Delete (local unhide)
    //  - own "Delete for both": Undo Delete (restore for both) + Undo Delete (Soft) (this device)
    //  - a partner's "Delete for both": nothing (MessageBubble hides the 3-dot button outright).
    if (message.isDeleted) {
        if (message.canUndoHide || message.canUndoDeleteForEveryone) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.console_home_action_undo_delete)) },
                onClick = onUndoDelete,
                leadingIcon = { UndoDeleteIcon() },
            )
        }
        if (!message.canUndoHide && message.canUndoDeleteForEveryone) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.console_home_action_undo_delete_soft)) },
                onClick = onSoftRestore,
                leadingIcon = { SoftUndoDeleteIcon() },
            )
        }
        return
    }
    // Soft-restored — still deleted for the partner, so read-only: Undo Delete (restore for both)
    // and Copy, nothing that would touch or point at a message the partner can't see.
    if (message.isSoftRestored) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.console_home_action_undo_delete)) },
            onClick = onUndoDelete,
            leadingIcon = { UndoDeleteIcon() },
        )
        if (message.body != null) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.console_home_action_copy)) },
                onClick = onCopy,
                leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
            )
        }
        return
    }
    // A FAILED message was never confirmed by the server — every other item below targets a
    // server-assigned id (Reply/Star/Pin/Info) or otherwise assumes a real message exists there
    // (Edit/Copy read message.body, which a FAILED row still has, but editing/copying an unsent
    // message doesn't make sense) — so this is the one item shown, in place of all of them.
    if (message.isFromSelf && message.deliveryState == MessageDeliveryState.FAILED) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.console_home_action_retry_send)) },
            onClick = onRetrySend,
            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null) },
        )
        return
    }
    if (!message.isDeleted) {
        // Replying references this message's id as reply_to_id server-side, which 404s once the
        // message is actually deleted (_get_or_404 in message_service.py) — and a locally
        // hidden-for-me tombstone renders identically to a real delete (see the "Delete for me"
        // comment below), so there's no way to tell the two apart here to allow it selectively.
        // Hiding it on any tombstone keeps this consistent with Copy/Edit below rather than
        // leaving a menu item that silently error-toasts.
        DropdownMenuItem(
            text = { Text(stringResource(R.string.console_home_action_reply)) },
            onClick = onReply,
            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ReplyAll, contentDescription = null) },
        )
        onReplyAlbum?.let { replyAlbum ->
            DropdownMenuItem(
                text = { Text(stringResource(R.string.console_home_action_reply_album)) },
                onClick = replyAlbum,
                leadingIcon = { Icon(Icons.Rounded.Collections, contentDescription = null) },
            )
        }
    }
    if (message.canEditText) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.console_home_action_edit)) },
            onClick = onEdit,
            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
        )
    }
    if (!message.isDeleted && message.body != null) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.console_home_action_copy)) },
            onClick = onCopy,
            leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
        )
    }
    if (message.isFromSelf && !message.isDeleted) {
        // Own messages only, like Edit — but unlike Edit/Copy, not gated on `body != null`:
        // delivery/read status is identical regardless of whether the message has text, so this
        // applies to media messages too. Grouped with Copy as the two non-mutating "inspect this
        // message" actions, ahead of the organizational (Star/Pin) and destructive (Delete)
        // groups below.
        DropdownMenuItem(
            text = { Text(stringResource(R.string.console_home_action_info)) },
            onClick = onInfo,
            leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
        )
    }
    if (!message.isDeleted) {
        // Same 404-on-a-tombstone reasoning as Reply above — set_starred/set_pinned both go
        // through _get_or_404 server-side too. Ordered ahead of the two Delete items below —
        // Star/Pin are reversible, organizational actions and Delete is not, so grouping the
        // destructive pair together at the bottom (right before the similarly bulk/meta Select)
        // reads more logically than interleaving them.
        DropdownMenuItem(
            text = {
                Text(
                    stringResource(
                        if (message.isStarred) R.string.console_home_action_unstar else R.string.console_home_action_star,
                    ),
                )
            },
            onClick = onToggleStar,
            leadingIcon = {
                Icon(
                    if (message.isStarred) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = null,
                )
            },
        )
        DropdownMenuItem(
            text = {
                Text(
                    stringResource(
                        if (message.isPinned) R.string.console_home_action_unpin else R.string.console_home_action_pin,
                    ),
                )
            },
            onClick = onTogglePin,
            leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
        )
    }
    if (!message.isDeleted) {
        // Purely local — works on any message, own or partner's; never touches the server. Once
        // hidden, `message.isDeleted` becomes true from the UI's perspective, which naturally
        // removes this item from reappearing on it. Deliberately not gated on `message.body !=
        // null` like Copy/Edit above — deleting a media message is exactly as valid as deleting a
        // text one, unlike copying or editing its (currently nonexistent) text content.
        DropdownMenuItem(
            text = { Text(stringResource(R.string.console_home_action_delete_for_me)) },
            onClick = onHideForMe,
            leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
        )
    }
    // Needs the server-assigned id — not offered while a send is still in flight.
    if (message.isFromSelf && !message.isDeleted && message.isConfirmed) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.console_home_action_delete)) },
            onClick = onDelete,
            leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
        )
    }
    DropdownMenuItem(
        text = { Text(stringResource(R.string.console_home_action_select)) },
        onClick = onSelect,
        leadingIcon = { Icon(Icons.Rounded.Checklist, contentDescription = null) },
    )
}

/** WhatsApp-style centered context view, replacing the old anchored [DropdownMenu]s on both the
 * 3-dot menu and the long-press reaction picker (see TODOS.md's writeup this was built from for
 * why: an anchored popup has no notion of "stay clear of the header/composer/system nav bar," and
 * could render clipped or partly hidden behind the on-screen nav buttons near the bottom of the
 * list). A full-screen [Dialog] rather than a [Popup] anchored to the tapped bubble — matches this
 * app's other full-bleed dialogs (`CreatePollDialog`, `MediaPagerDialog`) and, being a real Dialog
 * window, always renders above the top bar/composer regardless of where in the tree it's called
 * from. [contentPadding] is the same `PaddingValues` the Scaffold hands its own content lambda —
 * since that already equals the topBar/bottomBar heights, padding this Dialog's own content box by
 * it and centering within what's left gives "vertically centered between the header and the
 * composer" for free, with no manual header/composer position measurement needed. The scrim itself
 * still covers the *entire* screen (including the header/composer), matching WhatsApp's own
 * treatment — only the centered content is inset. */
@Composable
private fun MessageContextOverlayHost(
    message: ConsoleMessage,
    kind: MessageContextOverlayKind,
    contentPadding: PaddingValues,
    onDismiss: () -> Unit,
    onReply: () -> Unit,
    onReplyAlbum: (() -> Unit)?,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onInfo: () -> Unit,
    onToggleStar: () -> Unit,
    onTogglePin: () -> Unit,
    onCopy: () -> Unit,
    onHideForMe: () -> Unit,
    onSelect: () -> Unit,
    onRetrySend: () -> Unit,
    onUndoDelete: () -> Unit,
    onSoftRestore: () -> Unit,
    onReact: (String) -> Unit,
    recentEmojis: List<String>,
    onEmojiUsed: (String) -> Unit,
) {
    // The trailing "+" in the quick-reaction row swaps that row for the full emoji picker (Emoji
    // tab only — no GIF/Reactions tabs), WhatsApp/Signal-style.
    var showFullEmojiPicker by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.5f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
        ) {
            // A plain Box(contentAlignment = Center) can't ever scroll, so a poll with many
            // options — or any other unusually tall bubble (a long text message, several
            // attachments) — could make the duplicated bubble + menu Column taller than the
            // space between header/composer, overflowing off-screen with no way to reach the
            // rest. verticalScroll fixes that for every case at once rather than special-casing
            // polls: short content still centers exactly as before (Arrangement.Center has
            // nothing to do until content actually exceeds the viewport), tall content simply
            // becomes scrollable instead of clipped — deliberately not capping the bubble's own
            // height with an internal scroll instead, which would hide poll options/message
            // content from view and defeat the point of the preview.
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    // Swallows taps on the bubble/menu itself so they don't fall through to the
                    // scrim's own dismiss-click behind it.
                    modifier = Modifier
                        .widthIn(max = 320.dp)
                        .padding(horizontal = 24.dp)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {}),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (message.isFromSelf) Arrangement.End else Arrangement.Start,
                    ) {
                        Box {
                            Card(
                                shape = messageBubbleShape(message.isFromSelf),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (message.isFromSelf) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                modifier = Modifier.widthIn(max = 280.dp),
                            ) {
                                MessageBubbleContent(
                                    message = message,
                                    isPlayingVoiceNote = false,
                                    isActiveVoiceNote = false,
                                    voiceNoteProgress = 0f,
                                    onPlayVoiceNote = {},
                                    isVotePending = false,
                                    onVotePoll = {},
                                    onClosePoll = {},
                                    isClosePollPending = false,
                                    onReplyPreviewClick = {},
                                    onExportDocument = { _, _ -> },
                                    onSaveDocumentToVault = {},
                                    isSaveToVaultPending = false,
                                    onPickerLaunch = {},
                                    onPickerResult = {},
                                )
                            }
                            // Read-only, unlike the real bubble's own pills — this is a visual
                            // snapshot for context while choosing a menu/reaction action, not a
                            // second live surface to remove a reaction from.
                            MessageReactionPills(
                                reactions = message.reactions,
                                onTapMine = {},
                                modifier = Modifier.align(Alignment.BottomStart).offset(x = 8.dp, y = 10.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(if (message.reactions.isNotEmpty()) 16.dp else 8.dp))
                    if (!showFullEmojiPicker) Surface(
                        // The reaction row is wider than this Column's 320dp-minus-padding cap, which
                        // squeezed the trailing "+" circle into a tall oval; let it take its natural
                        // width (still centered) so every item keeps its square size.
                        modifier = if (kind == MessageContextOverlayKind.REACTION_PICKER) {
                            Modifier.wrapContentWidth(unbounded = true)
                        } else {
                            Modifier
                        },
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        tonalElevation = 3.dp,
                        shadowElevation = 3.dp,
                    ) {
                        when (kind) {
                            MessageContextOverlayKind.MENU -> Column {
                                MessageContextMenuItems(
                                    message = message,
                                    onReply = onReply,
                                    onReplyAlbum = onReplyAlbum,
                                    onEdit = onEdit,
                                    onDelete = onDelete,
                                    onInfo = onInfo,
                                    onToggleStar = onToggleStar,
                                    onTogglePin = onTogglePin,
                                    onCopy = onCopy,
                                    onHideForMe = onHideForMe,
                                    onSelect = onSelect,
                                    onRetrySend = onRetrySend,
                                    onUndoDelete = onUndoDelete,
                                    onSoftRestore = onSoftRestore,
                                )
                            }
                            MessageContextOverlayKind.REACTION_PICKER -> run {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    REACTION_EMOJIS.forEach { emoji ->
                                        Text(
                                            text = emoji,
                                            style = MaterialTheme.typography.headlineSmall,
                                            modifier = Modifier
                                                .padding(horizontal = 4.dp)
                                                .clickable { onReact(emoji) },
                                        )
                                    }
                                    // Matches the emoji glyphs' own line height (headlineSmall) so the circle
                                    // is the same size as the emojis beside it, including at larger font scales.
                                    val emojiSize = with(LocalDensity.current) { MaterialTheme.typography.headlineSmall.lineHeight.toDp() }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .padding(start = 4.dp)
                                            .size(emojiSize)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                            .clickable { showFullEmojiPicker = true },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AddFilled,
                                            contentDescription = stringResource(R.string.console_home_reaction_more_emojis),
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(emojiSize * 0.6f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            // Full emoji picker for the "+" button: anchored to the bottom of the screen and
            // expanding upward like the composer's own emoji panel, rather than a compact popup.
            AnimatedVisibility(
                visible = showFullEmojiPicker && kind == MessageContextOverlayKind.REACTION_PICKER,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = expandVertically(expandFrom = Alignment.Bottom, animationSpec = tween(COMPOSER_PANEL_ANIMATION_MILLIS)),
                exit = shrinkVertically(shrinkTowards = Alignment.Bottom, animationSpec = tween(COMPOSER_PANEL_ANIMATION_MILLIS)),
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 3.dp,
                    shadowElevation = 3.dp,
                    // Swallows taps on empty picker areas so they don't hit the scrim's dismiss.
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {}),
                ) {
                    EmojiPickerPanel(
                        recentEmojis = recentEmojis,
                        onEmojiSelected = onReact,
                        onEmojiUsed = onEmojiUsed,
                        onSearchGifs = { _, _ -> emptyList() },
                        onTrendingGifs = { emptyList() },
                        onGifSelected = {},
                        partnerIsHere = false,
                        onReactionSelected = {},
                        showGifAndReactionsTabs = false,
                        modifier = Modifier.navigationBarsPadding().imePadding(),
                    )
                }
            }
        }
    }
}

@Composable
private fun ComposerBar(
    replyTarget: ReplyTarget?,
    editingMessage: ConsoleMessage?,
    // Hoisted up to HomeScreen (rather than this composable's own local remember, as before) so
    // the Edit/Reply triggers on message bubbles elsewhere in the tree can inspect the current
    // draft/edit-in-progress text before switching editingMessage out from under it — see
    // HomeScreen's wouldDiscardRealContent.
    text: TextFieldValue,
    onTextValueChange: (TextFieldValue) -> Unit,
    onCancelReply: () -> Unit,
    onCancelEdit: () -> Unit,
    onSubmit: (String) -> Unit,
    onSchedule: (String, Long) -> Unit,
    onTextChanged: (String) -> Unit,
    recentEmojis: List<String>,
    onEmojiUsed: (String) -> Unit,
    onSearchGifs: suspend (query: String, mature: Boolean) -> List<GifResult>,
    onTrendingGifs: suspend (mature: Boolean) -> List<GifResult>,
    onGifSelected: (GifResult) -> Unit,
    partnerIsHere: Boolean,
    isReactionEffectBusy: Boolean,
    onReactionSelected: (ReactionEvent) -> Unit,
    onLoadReactionAssets: suspend (mature: Boolean) -> AssetPack?,
    onLoadStickers: suspend (mature: Boolean) -> AssetPack?,
    onStickerSelected: (AssetTier, String) -> Unit,
    onAttachMedia: (List<android.net.Uri>) -> Unit,
    onAttachDocument: (android.net.Uri) -> Unit,
    onAttachLocation: (Double, Double) -> Unit,
    onCreatePoll: () -> Unit,
    onPickerLaunch: () -> Unit,
    onPickerResult: () -> Unit,
    isRecording: Boolean,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onCancelRecording: () -> Unit,
    onExpandedChanged: (Boolean) -> Unit,
    // Set true while a message's context overlay (see MessageContextOverlayHost) is open —
    // ConsoleNavigationBar hides for that case too (HomeScreen ORs it into the same signal
    // onExpandedChanged reports), but this composer has no way to know that on its own since it
    // isn't one of showEmojiPicker/showAttachPanel/isImeVisible below. Without this, the space
    // ConsoleNavigationBar would normally reserve for the system nav bar goes unclaimed during
    // that window and this composer can render underneath the on-screen nav buttons.
    forceNavigationBarsPadding: Boolean = false,
) {
    var showEmojiPicker by remember { mutableStateOf(false) }
    var showAttachPanel by remember { mutableStateOf(false) }
    var showSendOptionsMenu by remember { mutableStateOf(false) }
    var showScheduleSendDialog by remember { mutableStateOf(false) }
    val androidContext = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    // Reactive IME-visibility check — WindowInsets.ime is backed by live inset state, so reading
    // its bottom value here (rather than LocalSoftwareKeyboardController's fire-and-forget
    // show()/hide()) recomposes whenever the system keyboard actually opens or closes.
    val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val isExpanded = isImeVisible || showEmojiPicker || showAttachPanel
    LaunchedEffect(isExpanded) { onExpandedChanged(isExpanded) }
    // Reset immediately if this composer leaves composition (e.g. switching away from the
    // Messages tab) while a panel or the keyboard was open, so the host doesn't keep its nav bar
    // hidden for a tab this composer no longer belongs to.
    DisposableEffect(Unit) { onDispose { onExpandedChanged(false) } }
    // A message's context overlay opening (long-press) closes any open emoji/attach panel so the
    // isolated bubble isn't shown with those still stacked beneath it.
    LaunchedEffect(forceNavigationBarsPadding) {
        if (forceNavigationBarsPadding) {
            showEmojiPicker = false
            showAttachPanel = false
        }
    }
    // Nothing here sends: gallery picks, camera captures and documents all open the send preview.
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(MEDIA_SELECTION_LIMIT),
    ) { uris ->
        onPickerResult()
        if (uris.isNotEmpty()) onAttachMedia(uris)
    }
    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        onPickerResult()
        uri?.let(onAttachDocument)
    }
    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted -> if (granted) onStartRecording() }

    // One-shot current-location capture for the "Location" attach option — deliberately simpler
    // than Live Location's own permission flow (LiveLocationScreen.kt): no background-location
    // cascade at all, since a single share never needs ACCESS_BACKGROUND_LOCATION.
    var pendingLocationConfirm by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    val locationFetchErrorMessage = stringResource(R.string.console_home_location_fetch_error)
    fun startLocationFetch() {
        fetchCurrentLocationForShare(
            context = androidContext,
            onResult = { lat, lng -> pendingLocationConfirm = lat to lng },
            onFailure = { Toast.makeText(androidContext, locationFetchErrorMessage, Toast.LENGTH_LONG).show() },
        )
    }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted -> if (granted) startLocationFetch() }
    fun handleLocationClick() {
        if (hasFineLocationPermission(androidContext)) {
            startLocationFetch()
        } else {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    val cameraCapture = rememberCameraCapture(
        onImageCaptured = { onAttachMedia(listOf(it)) },
        onVideoCaptured = { onAttachMedia(listOf(it)) },
    )

    var recordingElapsedSeconds by remember { mutableStateOf(0) }
    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingElapsedSeconds = 0
            while (true) {
                delay(1_000)
                recordingElapsedSeconds++
            }
        }
    }

    // Deliberately NO plain imePadding() here — ConsoleTabsScreen's outer Column owns that (see
    // its own comment for why keyboard-avoidance has to happen there, not here, for the whole tab
    // strip to move together). navigationBarsPadding() is normally skipped too, for the same
    // reason: ConsoleNavigationBar already reserves the system nav bar's height via
    // NavigationBarDefaults.windowInsets, so adding it here as well would double-count that inset.
    // But that only holds while the nav bar is actually visible — while it's hidden (see
    // ConsoleTabsScreen's isMessagesComposerExpanded), nothing else is left to reserve that space,
    // so this composer (or the emoji picker/attach panel below it) would otherwise render
    // underneath the system nav bar and be unreachable there. The plain keyboard doesn't need
    // this: WindowInsets.ime's value already accounts for the space behind it, imePadding() alone
    // clears the nav bar too. forceNavigationBarsPadding covers the one case that isn't otherwise
    // visible to this composer at all — a message's context overlay open elsewhere in the list
    // (see that param's own doc comment) — this was the gap behind an earlier report of the
    // composer rendering behind the system nav buttons specifically while that overlay was open.
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .then(
                if (showEmojiPicker || showAttachPanel || forceNavigationBarsPadding) {
                    Modifier.navigationBarsPadding()
                } else {
                    Modifier
                },
            ),
    ) {
        val replyOrEditPreview = replyTarget?.let { it.message to R.string.console_home_replying_to_label }
            ?: editingMessage?.let { it to R.string.console_home_editing_label }
        if (replyOrEditPreview != null) {
            val (previewMessage, labelRes) = replyOrEditPreview
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                val thumbnail = previewMessage.attachment?.takeIf { it.kind != MessageAttachmentKind.DOCUMENT }
                if (thumbnail != null) {
                    AsyncImage(
                        model = thumbnail.filePath,
                        contentDescription = null,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.size(36.dp).clip(RoundedCornerShape(6.dp)),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = quotedMessageText(
                            body = previewMessage.body,
                            kind = previewMessage.toReplyPreviewKind(),
                            album = replyTarget?.album,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                    )
                }
                IconButton(onClick = { if (replyTarget != null) onCancelReply() else onCancelEdit() }) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.console_pin_cancel))
                }
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            if (isRecording) {
                IconButton(onClick = onCancelRecording) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.console_home_cancel_recording_action))
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                    Text(
                        text = stringResource(R.string.console_home_recording_label, formatDuration(recordingElapsedSeconds * 1_000L)),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                FilledIconButton(
                    onClick = onStopRecording,
                    shape = CircleShape,
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(Icons.Rounded.Stop, contentDescription = stringResource(R.string.console_home_stop_recording_action))
                }
            } else {
                IconButton(
                    onClick = {
                        val opening = !showEmojiPicker
                        showEmojiPicker = opening
                        if (opening) {
                            // Replaces the keyboard rather than stacking above it — clearing
                            // focus collapses the IME so the panel takes its spot instead of
                            // both eating screen space at once.
                            showAttachPanel = false
                            focusManager.clearFocus()
                            keyboardController?.hide()
                        } else {
                            keyboardController?.show()
                        }
                    },
                ) {
                    Icon(Icons.Rounded.EmojiEmotions, contentDescription = stringResource(R.string.console_home_emoji_action))
                }
                // Signal-style pill: text field, emoji button, and attach button share one
                // fully-rounded container instead of each sitting in its own square field/button.
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                ) {
                    TextField(
                        value = text,
                        onValueChange = {
                            onTextValueChange(it)
                            onTextChanged(it.text)
                        },
                        placeholder = { Text(stringResource(R.string.console_home_composer_hint)) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .onFocusChanged {
                                if (it.isFocused) {
                                    showEmojiPicker = false
                                    showAttachPanel = false
                                }
                            },
                        maxLines = 4,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent,
                        ),
                    )
                    IconButton(
                        onClick = {
                            val opening = !showAttachPanel
                            showAttachPanel = opening
                            if (opening) {
                                showEmojiPicker = false
                                focusManager.clearFocus()
                                keyboardController?.hide()
                            } else {
                                keyboardController?.show()
                            }
                        },
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.console_home_attach_action))
                    }
                }
                Spacer(modifier = Modifier.width(4.dp))
                // Saving an edit of a photo/video/document with an empty box removes its text, so
                // the button has to stay Send there rather than turning into the mic.
                val canSubmit = text.text.isNotBlank() || editingMessage?.attachment != null
                Box {
                    // FilledIconButton has no onLongClick param, so the button itself is a plain
                    // Box styled to match FilledIconButton's own look (primary container + circle
                    // shape), driven by Modifier.combinedClickable instead — same "drop the
                    // component-level click param, apply combinedClickable by hand" shape the
                    // message bubble's own Card already uses for its tap/long-press pair.
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .combinedClickable(
                                onClick = {
                                    if (canSubmit) {
                                        onSubmit(text.text)
                                        onTextValueChange(TextFieldValue(""))
                                        onTextChanged("")
                                        showEmojiPicker = false
                                    } else {
                                        val hasPermission = ContextCompat.checkSelfPermission(
                                            androidContext,
                                            Manifest.permission.RECORD_AUDIO,
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (hasPermission) {
                                            onStartRecording()
                                        } else {
                                            recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                },
                                // Only meaningful with real text typed — scheduling a voice note
                                // isn't a thing this feature covers (see the TODOS.md writeup:
                                // text-only for v1), so a long-press while the button shows the
                                // mic icon does nothing. Nor is an edit something to schedule.
                                onLongClick = { if (text.text.isNotBlank() && editingMessage == null) showSendOptionsMenu = true },
                            ),
                    ) {
                        if (canSubmit) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Send,
                                contentDescription = stringResource(R.string.console_home_send_action),
                                tint = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Icon(
                                Icons.Rounded.Mic,
                                contentDescription = stringResource(R.string.console_home_record_voice_action),
                                tint = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                    DropdownMenu(expanded = showSendOptionsMenu, onDismissRequest = { showSendOptionsMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.console_home_send_action)) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null) },
                            onClick = {
                                showSendOptionsMenu = false
                                onSubmit(text.text)
                                onTextValueChange(TextFieldValue(""))
                                onTextChanged("")
                                showEmojiPicker = false
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.console_home_schedule_send_action)) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ScheduleSend, contentDescription = null) },
                            onClick = {
                                showSendOptionsMenu = false
                                showScheduleSendDialog = true
                            },
                        )
                    }
                }
            }
        }

        if (showScheduleSendDialog) {
            ScheduleSendDialog(
                onDismiss = { showScheduleSendDialog = false },
                onConfirm = { scheduledAtEpochMillis ->
                    onSchedule(text.text, scheduledAtEpochMillis)
                    onTextValueChange(TextFieldValue(""))
                    onTextChanged("")
                    showEmojiPicker = false
                    showScheduleSendDialog = false
                },
            )
        }

        // Below the input row, WhatsApp/Signal-style — was above it before. Wrapped in
        // AnimatedVisibility (rather than a plain `if`) so it expands/collapses in place instead
        // of popping in abruptly; the shared COMPOSER_PANEL_ANIMATION_MILLIS duration keeps this
        // in sync with ConsoleTabsScreen's bottom nav bar collapsing away at the same time.
        AnimatedVisibility(
            visible = showEmojiPicker,
            enter = expandVertically(animationSpec = tween(COMPOSER_PANEL_ANIMATION_MILLIS)),
            exit = shrinkVertically(animationSpec = tween(COMPOSER_PANEL_ANIMATION_MILLIS)),
        ) {
            EmojiPickerPanel(
                recentEmojis = recentEmojis,
                onEmojiSelected = { emoji ->
                    val newText = text.text + emoji
                    onTextValueChange(TextFieldValue(text = newText, selection = TextRange(newText.length)))
                    onTextChanged(newText)
                },
                onEmojiUsed = onEmojiUsed,
                onSearchGifs = onSearchGifs,
                onTrendingGifs = onTrendingGifs,
                onGifSelected = { gif ->
                    showEmojiPicker = false
                    onGifSelected(gif)
                },
                partnerIsHere = partnerIsHere,
                isReactionEffectPlaying = isReactionEffectBusy,
                onLoadReactionAssets = onLoadReactionAssets,
                onLoadStickers = onLoadStickers,
                onStickerSelected = { tier, id ->
                    showEmojiPicker = false
                    onStickerSelected(tier, id)
                },
                onReactionSelected = { effect ->
                    showEmojiPicker = false
                    onReactionSelected(effect)
                },
            )
        }
        AnimatedVisibility(
            visible = showAttachPanel,
            enter = expandVertically(animationSpec = tween(COMPOSER_PANEL_ANIMATION_MILLIS)),
            exit = shrinkVertically(animationSpec = tween(COMPOSER_PANEL_ANIMATION_MILLIS)),
        ) {
            AttachPanel(
                onGalleryClick = {
                    showAttachPanel = false
                    onPickerLaunch()
                    imagePickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                },
                onCameraClick = {
                    showAttachPanel = false
                    cameraCapture.launchCamera()
                },
                onRecordVideoClick = {
                    showAttachPanel = false
                    cameraCapture.launchVideoCamera()
                },
                onDocumentClick = {
                    showAttachPanel = false
                    onPickerLaunch()
                    documentPickerLauncher.launch(arrayOf("application/pdf"))
                },
                onPollClick = {
                    showAttachPanel = false
                    onCreatePoll()
                },
                onLocationClick = {
                    showAttachPanel = false
                    handleLocationClick()
                },
            )
        }
        pendingLocationConfirm?.let { (lat, lng) ->
            LocationConfirmDialog(
                lat = lat,
                lng = lng,
                onConfirm = {
                    onAttachLocation(lat, lng)
                    pendingLocationConfirm = null
                },
                onDismiss = { pendingLocationConfirm = null },
            )
        }
    }
}

/** How far in the future a Schedule Send must land, at minimum — comfortably clears the server's
 * own 60s sweep interval, so nothing scheduled reads as "basically immediate" (see the TODOS.md
 * writeup this was built from). Re-checked live against the actual current time (not just as the
 * time picker's own floor, which Material3's bare [TimePicker] has no date/time-of-day concept at
 * all — it only ever picks an hour/minute) so leaving the dialog open past the original floor
 * doesn't let a stale selection slip through unnoticed. */
private const val MIN_SCHEDULE_LEAD_MILLIS = 15 * 60 * 1000L

/** Schedule Send's date+time picker, reached via the composer Send button's long-press menu.
 * Date floor is today (in the user's local calendar — see [todayFloorUtcMillis]'s own comment for
 * why that needs care with Material3's UTC-based [DatePicker]); time floor is
 * [MIN_SCHEDULE_LEAD_MILLIS] from now. The date picker only blocks picking a date before today, and
 * Material3's bare [TimePicker] has no floor concept of its own at all — so today's date combined
 * with an earlier time is fully pickable through the pickers themselves; the combined result is
 * validated live instead (`isTooSoon` below), disabling Schedule and showing why, rather than
 * silently snapping an invalid pick to "now" the way an earlier version of this dialog did. Reuses
 * [AppTimePickerDialog]/[Long.withDate]/[Long.withTime], the same Material3 time-picker wrapper
 * Calendar's own `EventEditorDialog` uses for event start/end times — Material3 ships no
 * ready-made `TimePickerDialog` of its own. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleSendDialog(
    onDismiss: () -> Unit,
    onConfirm: (scheduledAtEpochMillis: Long) -> Unit,
) {
    val context = LocalContext.current
    var selectedEpochMillis by remember { mutableStateOf(System.currentTimeMillis() + MIN_SCHEDULE_LEAD_MILLIS) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val dateFormatter = remember(context) { DateFormat.getMediumDateFormat(context) }
    val timeFormatter = remember(context) { DateFormat.getTimeFormat(context) }
    // Recomputed on every recomposition (cheap, no ticking timer needed) — freshly reflects
    // whether the currently-picked date+time combination is still far enough out, right after
    // picking a new date or time, and again at the moment Schedule is actually tapped.
    val isTooSoon = selectedEpochMillis < System.currentTimeMillis() + MIN_SCHEDULE_LEAD_MILLIS

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.console_home_schedule_dialog_title)) },
        text = {
            Column {
                ScheduleFieldRow(
                    label = stringResource(R.string.console_home_schedule_date_action),
                    value = dateFormatter.format(Date(selectedEpochMillis)),
                    icon = Icons.Rounded.Event,
                    onClick = { showDatePicker = true },
                )
                ScheduleFieldRow(
                    label = stringResource(R.string.console_home_schedule_time_action),
                    value = timeFormatter.format(Date(selectedEpochMillis)),
                    icon = Icons.Rounded.Schedule,
                    onClick = { showTimePicker = true },
                )
                if (isTooSoon) {
                    Text(
                        text = stringResource(R.string.console_home_schedule_too_soon_warning),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(selectedEpochMillis) },
                enabled = !isTooSoon,
            ) {
                Text(stringResource(R.string.console_home_schedule_confirm_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.console_pin_cancel)) }
        },
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedEpochMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis >= todayFloorUtcMillis()
            },
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { selectedEpochMillis = selectedEpochMillis.withDate(it) }
                        showDatePicker = false
                    },
                ) { Text(stringResource(R.string.console_pin_continue)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.console_pin_cancel)) }
            },
        ) { DatePicker(state = datePickerState) }
    }

    if (showTimePicker) {
        AppTimePickerDialog(
            initialEpochMillis = selectedEpochMillis,
            onDismissRequest = { showTimePicker = false },
            onConfirm = { hour, minute ->
                selectedEpochMillis = selectedEpochMillis.withTime(hour, minute)
                showTimePicker = false
            },
        )
    }
}

/** Today's local calendar date, expressed as the UTC-midnight epoch millis Material3's
 * [DatePicker]/[SelectableDates] actually compares against — its grid operates in UTC regardless
 * of device timezone (a documented Material3 design choice, to sidestep DST arithmetic), so
 * comparing against a plain local-timezone `Calendar` floor would be off by the local UTC offset
 * near a day boundary. [java.time.LocalDate.now] with an explicit [java.time.ZoneOffset.UTC]
 * anchor is the standard pattern for this. */
private fun todayFloorUtcMillis(): Long =
    java.time.LocalDate.now().atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()

@Composable
private fun ScheduleFieldRow(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(modifier = Modifier.padding(start = 16.dp)) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = value, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

/** WhatsApp-style separator between groups of messages sent on different calendar days —
 * rendered in the message list wherever a message's day differs from the one before it. */
@Composable
private fun DateDivider(epochMillis: Long) {
    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        Text(
            text = dateDividerLabel(epochMillis),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

/** "Today"/"Yesterday" for the last 2 days, the weekday name for the rest of the past week, and
 * a locale-formatted date beyond that — same day-bucket boundaries WhatsApp itself uses. */
@Composable
private fun dateDividerLabel(epochMillis: Long): String {
    val context = LocalContext.current
    val now = System.currentTimeMillis()
    return when {
        isSameDay(epochMillis, now) -> stringResource(R.string.console_home_date_divider_today)
        isSameDay(epochMillis, now - DateUtils.DAY_IN_MILLIS) -> stringResource(R.string.console_home_date_divider_yesterday)
        now - epochMillis < 6 * DateUtils.DAY_IN_MILLIS -> DateFormat.format("EEEE", Date(epochMillis)).toString()
        else -> DateFormat.getDateFormat(context).format(Date(epochMillis))
    }
}

internal fun isSameDay(epochMillisA: Long, epochMillisB: Long): Boolean {
    val calendarA = Calendar.getInstance().apply { timeInMillis = epochMillisA }
    val calendarB = Calendar.getInstance().apply { timeInMillis = epochMillisB }
    return calendarA.get(Calendar.YEAR) == calendarB.get(Calendar.YEAR) &&
        calendarA.get(Calendar.DAY_OF_YEAR) == calendarB.get(Calendar.DAY_OF_YEAR)
}

/** Formats a duration for both voice-note playback labels and the live recording ticker. */
private fun formatDuration(millis: Long): String {
    val totalSeconds = millis / 1_000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
}

private fun hasFineLocationPermission(context: android.content.Context): Boolean =
    ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED

/** One-shot current-location fetch for the "Location" attach option — deliberately the simpler
 * [com.google.android.gms.location.FusedLocationProviderClient.getCurrentLocation] call, not
 * [LiveLocationService][com.wwwescape.deviceinfox.console.data.location.LiveLocationService]'s
 * continuous `requestLocationUpdates`: this is a single snapshot while the Console is
 * foregrounded, not a background-surviving share, so there's no service/notification involved. */
private fun fetchCurrentLocationForShare(
    context: android.content.Context,
    onResult: (lat: Double, lng: Double) -> Unit,
    onFailure: () -> Unit,
) {
    // Lint's MissingPermission check only traces an inline ContextCompat.checkSelfPermission
    // guard in the same function as the permission-required call — it doesn't follow through
    // hasFineLocationPermission()'s own identical check, so this is deliberately duplicated here
    // rather than relying on the caller (handleLocationClick) having already checked it. Matches
    // LiveLocationService.startLocationUpdates()'s own inline-check shape for the same reason.
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) !=
        PackageManager.PERMISSION_GRANTED
    ) {
        onFailure()
        return
    }
    val client = LocationServices.getFusedLocationProviderClient(context)
    client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, CancellationTokenSource().token)
        .addOnSuccessListener { location ->
            if (location != null) onResult(location.latitude, location.longitude) else onFailure()
        }
        .addOnFailureListener { onFailure() }
}

