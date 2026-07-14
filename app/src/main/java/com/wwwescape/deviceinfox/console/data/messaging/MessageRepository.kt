package com.wwwescape.deviceinfox.console.data.messaging

import android.net.Uri
import androidx.room.withTransaction
import com.wwwescape.deviceinfox.console.data.db.AttachmentDao
import com.wwwescape.deviceinfox.console.data.db.AttachmentEntity
import com.wwwescape.deviceinfox.console.data.db.ConsoleDatabase
import com.wwwescape.deviceinfox.console.data.db.HiddenMessageDao
import com.wwwescape.deviceinfox.console.data.db.HiddenMessageEntity
import com.wwwescape.deviceinfox.console.data.db.MessageDao
import com.wwwescape.deviceinfox.console.data.db.MessageDeliveryState
import com.wwwescape.deviceinfox.console.data.db.MessageEntity
import com.wwwescape.deviceinfox.console.data.db.MessageWithDetails
import com.wwwescape.deviceinfox.console.data.db.PartnerRepository
import com.wwwescape.deviceinfox.console.data.db.PollOptionDao
import com.wwwescape.deviceinfox.console.data.db.PollOptionEntity
import com.wwwescape.deviceinfox.console.data.db.ReactionDao
import com.wwwescape.deviceinfox.console.data.db.ReactionEntity
import com.wwwescape.deviceinfox.console.data.db.SoftRestoredMessageDao
import com.wwwescape.deviceinfox.console.data.db.SoftRestoredMessageEntity
import com.wwwescape.deviceinfox.console.data.db.VoiceNoteDao
import com.wwwescape.deviceinfox.console.data.db.VoiceNoteEntity
import com.wwwescape.deviceinfox.console.data.network.ConsoleApiException
import com.wwwescape.deviceinfox.console.data.network.ConsoleWebSocketClient
import com.wwwescape.deviceinfox.console.data.network.MessagesApi
import com.wwwescape.deviceinfox.console.data.network.WsEvent
import com.wwwescape.deviceinfox.console.data.network.consoleApiCall
import com.wwwescape.deviceinfox.console.data.network.dto.MediaCategoryDto
import com.wwwescape.deviceinfox.console.data.network.dto.MessageCreateDto
import com.wwwescape.deviceinfox.console.data.network.dto.MessageIdsBulkDto
import com.wwwescape.deviceinfox.console.data.network.dto.MessageOutDto
import com.wwwescape.deviceinfox.console.data.network.dto.MessageTypeDto
import com.wwwescape.deviceinfox.console.data.network.dto.MessageUpdateDto
import com.wwwescape.deviceinfox.console.data.network.dto.PollCreateDto
import com.wwwescape.deviceinfox.console.data.network.dto.PollOptionCreateDto
import com.wwwescape.deviceinfox.console.data.network.dto.PollVoteUpdateDto
import com.wwwescape.deviceinfox.console.data.network.dto.ReactionCreateDto
import com.wwwescape.deviceinfox.console.data.network.dto.isoDateTimeToEpochMillis
import com.wwwescape.deviceinfox.console.data.network.dto.toIsoDateTimeString
import com.wwwescape.deviceinfox.console.data.presence.PresenceRepository
import com.wwwescape.deviceinfox.console.data.settings.ConsoleSettingsRepository
import com.wwwescape.deviceinfox.console.push.ConsolePushNotifier
import com.wwwescape.deviceinfox.console.push.PushCategory
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonPrimitive
import kotlin.time.Duration.Companion.minutes
import retrofit2.HttpException

private const val STALE_SENDING_THRESHOLD_MILLIS = 5 * 60 * 1000L

/** 404/405 = the server predates the bulk receipt endpoints. */
private val BULK_UNSUPPORTED_STATUSES = setOf(404, 405)

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class MessageRepository @Inject constructor(
    private val database: ConsoleDatabase,
    private val messageDao: MessageDao,
    private val hiddenMessageDao: HiddenMessageDao,
    private val softRestoredMessageDao: SoftRestoredMessageDao,
    private val reactionDao: ReactionDao,
    private val attachmentDao: AttachmentDao,
    private val voiceNoteDao: VoiceNoteDao,
    private val pollOptionDao: PollOptionDao,
    private val partnerRepository: PartnerRepository,
    private val mediaStorage: MediaStorage,
    private val messagesApi: MessagesApi,
    private val webSocketClient: ConsoleWebSocketClient,
    private val json: Json,
    private val presenceRepository: PresenceRepository,
    private val pushNotifier: ConsolePushNotifier,
    private val consoleSettingsRepository: ConsoleSettingsRepository,
) {
    /** Same reasoning as `ServerPairingRepository`'s scope — kicks off the initial history sync
     * the moment this singleton is created, rather than only reacting to a Room `Flow` that's
     * always immediately available. */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Guards every individual [loadOlderMessages] call — both the background backfill loop
     * ([backfillFullHistoryIfNeeded]) and a user's own manual scroll-to-top
     * (`HomeViewModel.loadOlderMessages`) call the exact same function, and without this they
     * could race: both reading [MessageDao.oldestMessageTimestamp] at once and fetching
     * overlapping pages. `@Upsert` means that could never corrupt anything, but it'd waste a
     * request and could return an inconsistent `hasMore` to whichever caller's page landed second.
     * The mutex just serializes them — the manual call briefly waits for whatever backfill page is
     * already in flight, then proceeds normally against the now-advanced cursor. */
    private val loadOlderMutex = Mutex()

    /** Separate from [loadOlderMutex] — guards a whole backfill *session* (the entire walk to
     * exhaustion), not one page, so a cold start and an almost-immediate reconnect both calling
     * [backfillFullHistoryIfNeeded] don't run two redundant full walks concurrently. */
    private val backfillMutex = Mutex()

    /** Ids this process currently has an active send/resend coroutine running for — read by
     * [sweepStaleSendingMessages] so it never marks one of these FAILED out from under a send
     * that's genuinely still in flight (e.g. a slow upload that outlives a brief WS reconnect).
     * Doesn't need to survive a process restart — a restart is exactly the case
     * [sweepStaleSendingMessages] exists to resolve. */
    private val activeSendIdsMutex = Mutex()
    private val activeSendIds = mutableSetOf<String>()

    /** Runs [block] in this repository's own app-lifetime [scope] rather than the caller's, so a
     * send survives its caller being cancelled — `HomeViewModel` launches sends in
     * `viewModelScope`, and `ConsoleActivity` is `finish()`'d the moment the app is backgrounded,
     * which used to cancel the in-flight request mid-way. That cancellation skipped the
     * `performXSend` catch block's FAILED write too (a suspend DAO call in an already-cancelled
     * coroutine just rethrows), stranding the bubble on its clock icon. The caller still awaits
     * the result (and any error) normally while it's alive; once it's gone, the send just
     * finishes on its own and resolves the row to SENT or FAILED either way. */
    private suspend fun <T> trackingActiveSend(id: String, block: suspend () -> T): T =
        scope.async {
            activeSendIdsMutex.withLock { activeSendIds.add(id) }
            try {
                block()
            } finally {
                activeSendIdsMutex.withLock { activeSendIds.remove(id) }
            }
        }.await()

    /** Declared before `init` — its coroutines can reach these before construction finishes. */
    private val mediaFetchSemaphore = Semaphore(MEDIA_FETCH_PARALLELISM)
    private val mediaFetchInFlightMutex = Mutex()
    private val mediaFetchInFlight = mutableSetOf<String>()

    private suspend fun activeSendIdsSnapshot(): List<String> = activeSendIdsMutex.withLock { activeSendIds.toList() }

    init {
        scope.launch {
            // If Room already has messages cached (true for every cold start except a fresh
            // pairing/install), there's no reason to keep the blocking "Loading…" screen up while
            // syncConversation() talks to the network — `conversation` below already has real,
            // renderable data this instant, and sync can happen invisibly in the background the
            // same way a WS-reconnect resync already does. Only a genuinely empty local cache has
            // to wait for the first fetch, since there's nothing else to show meanwhile.
            if (messageDao.newestMessageTimestamp() != null) {
                _isInitialSyncing.value = false
            }
            // Always cleared, success or failure — this only gates a one-time "Loading…" screen
            // on cold start, not a retry mechanism, so a network failure shouldn't strand the UI
            // blocked forever.
            try {
                syncConversation()
            } finally {
                _isInitialSyncing.value = false
            }
            // After sync, not before: a message that actually did reach the server gets
            // reconciled to its real confirmed row by syncConversation() above first, so this
            // never has to guess wrong about a send that only looks stuck. See
            // sweepStaleSendingMessages' own doc comment.
            runCatching { sweepStaleSendingMessages() }
            // Runs after the above, never blocking it — recent messages are already visible by
            // this point, and the walk back to the very start of history happens invisibly behind
            // that, exactly like a WS-reconnect resync already does.
            backfillFullHistoryIfNeeded()
        }
        // Catches a message stuck in SENDING for other reasons than "the app was never reopened"
        // (e.g. the app stayed open on a stable connection the whole time, so neither the cold-
        // start sweep above nor a reconnect ever fired) — cheap enough (one DB statement) to just
        // poll for on a plain in-process timer rather than reaching for WorkManager. Only while
        // the console is open, though: this singleton outlives it (FCM pushes keep the process
        // around), and a timer ticking every minute in a backgrounded app is a needless wakeup.
        scope.launch {
            webSocketClient.consoleOpen.collectLatest { open ->
                if (!open) return@collectLatest
                while (true) {
                    delay(1.minutes)
                    runCatching { sweepStaleSendingMessages() }
                }
            }
        }
        // Each event is individually caught — collect() would otherwise stop processing every
        // later event the moment a single malformed one threw.
        scope.launch { webSocketClient.events.collect { event -> runCatching { handleWsEvent(event) } } }
        // Catches up on anything sent while this device's console was closed (the WebSocket
        // wasn't connected to receive it live) — fires on the very first connect and every
        // reconnect after, see ConsoleWebSocketClient.connected's doc comment. Also re-attempts
        // backfill here, not just on cold start: a reconnect is exactly the moment network just
        // came back, which is precisely when a previously-failed backfill deserves a retry rather
        // than waiting for the next full app restart. No-ops instantly once already complete (a
        // DataStore read behind [backfillMutex]), so calling it opportunistically on every
        // reconnect costs nothing in the common case.
        scope.launch {
            webSocketClient.connected.collect {
                runCatching { syncConversation(); markIncomingAsDelivered() }
                runCatching { sweepStaleSendingMessages() }
                backfillFullHistoryIfNeeded()
            }
        }
    }

    /** Walks all the way back to the start of the conversation via repeated [loadOlderMessages]
     * calls, so Room ends up mirroring the *entire* message history rather than only whatever's
     * been scrolled to (see TODOS.md's "full local history mirror" item for the full reasoning).
     * Gated by [ConsoleSettingsRepository.isHistoryFullyBackfilled] so a completed backfill is a
     * one-time cost, never re-verified on a later cold start. On failure (no network, etc.) the
     * flag is simply left false — nothing is marked done, so the next call (the other call site in
     * [init], or a later reconnect) resumes for free from wherever
     * [MessageDao.oldestMessageTimestamp] currently sits, with no separate resume-token
     * bookkeeping needed. */
    private suspend fun backfillFullHistoryIfNeeded() {
        backfillMutex.withLock {
            if (consoleSettingsRepository.isHistoryFullyBackfilled.first()) return@withLock
            runCatching {
                while (fetchOlderPageFromServer()) {
                    // Keep paging older until a short/empty page signals history is exhausted.
                }
            }.onSuccess { consoleSettingsRepository.setHistoryFullyBackfilled(true) }
        }
    }

    private val _isInitialSyncing = MutableStateFlow(true)

    /** True only for the very first [syncConversation] on cold start (construction) — reconnect
     * resyncs from `webSocketClient.connected` never touch this, so the blocking "Loading…" UI
     * this backs only ever appears once per session, not on every reconnect. */
    val isInitialSyncing: StateFlow<Boolean> = _isInitialSyncing.asStateFlow()

    private val _conversationWipedEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Fires only when the *partner's* device wipes the conversation (the WS-delivered side of
     * [wipeConversation]) — this device's own trigger doesn't need to tell itself anything, the
     * Settings screen already has its own success/failure feedback for that. */
    val conversationWipedEvent: SharedFlow<Unit> = _conversationWipedEvent.asSharedFlow()

    /** How many of the newest messages [conversation] loads. Grows as the user scrolls up
     * ([loadOlderMessages]) or jumps to an older message ([ensureMessageVisible]); [NO_LIMIT]
     * while in-chat search is open, since search filters client-side over the loaded list. */
    private val conversationWindow = MutableStateFlow(INITIAL_WINDOW)
    private val showFullHistory = MutableStateFlow(false)

    /** Opened while in-chat search is active so matches in older history are found too. */
    fun setShowFullHistory(show: Boolean) {
        showFullHistory.value = show
    }

    private val selfIdFlow: Flow<String?> = partnerRepository.selfProfile.map { it?.id }.distinctUntilChanged()

    /** One shared, hot query for every collector (the Messages screen, read-marking, Message
     * info…) instead of each one running its own full re-query on every Room invalidation.
     * `replay = 1` + no replay expiry means re-entering the Messages screen renders the last
     * known list on the very first frame, WhatsApp-style, while Room re-validates behind it. */
    val conversation: Flow<List<ConsoleMessage>> = combine(
        combine(conversationWindow, showFullHistory) { window, full -> if (full) NO_LIMIT else window }
            .distinctUntilChanged()
            .flatMapLatest { limit -> messageDao.observeRecentConversation(limit) },
        selfIdFlow,
        hiddenMessageDao.observeAllHiddenIds(),
        softRestoredMessageDao.observeAllIds(),
    ) { messages, selfId, hiddenIds, softRestoredIds ->
        val hiddenIdSet = hiddenIds.toSet()
        val softRestoredIdSet = softRestoredIds.toSet()
        messages.map {
            it.toConsoleMessage(selfPartnerId = selfId, hiddenIds = hiddenIdSet, softRestoredIds = softRestoredIdSet)
        }
    }
        .flowOn(Dispatchers.Default)
        .shareIn(scope, SharingStarted.WhileSubscribed(stopTimeoutMillis = 30_000), replay = 1)

    /** One message, live — for the Message info screen. */
    fun observeMessage(messageId: String): Flow<ConsoleMessage?> = combine(
        messageDao.observeById(messageId),
        selfIdFlow,
        hiddenMessageDao.observeAllHiddenIds(),
        softRestoredMessageDao.observeAllIds(),
    ) { message, selfId, hiddenIds, softRestoredIds ->
        message?.toConsoleMessage(selfPartnerId = selfId, hiddenIds = hiddenIds.toSet(), softRestoredIds = softRestoredIds.toSet())
    }

    /** Incoming unread message ids, live — cheap id-only query that drives read-marking. */
    val unreadIncomingIds: Flow<List<String>> = selfIdFlow.flatMapLatest { selfId ->
        if (selfId == null) flowOf(emptyList()) else messageDao.observeUnreadIncomingIds(selfId)
    }

    /** Grows [conversation]'s window so [messageId] is inside it, paging older history in from
     * the server first if it isn't cached locally yet. Returns false if it doesn't exist at all
     * (history exhausted). Suspends until [conversation] has actually emitted it. */
    suspend fun ensureMessageVisible(messageId: String): Boolean {
        var target = messageDao.getById(messageId)
        while (target == null) {
            val hasMore = fetchOlderPageFromServer()
            target = messageDao.getById(messageId)
            if (target == null && !hasMore) return false
        }
        val needed = messageDao.countAtOrAfter(target.sentAtEpochMillis) + WINDOW_STEP / 4
        conversationWindow.update { maxOf(it, needed) }
        return withTimeoutOrNull(VISIBLE_WAIT_TIMEOUT_MILLIS) {
            conversation.first { list -> list.any { it.id == messageId } }
        } != null
    }

    /** Backs the Starred messages screen. [MessageDao.observeStarred] already excludes a real
     * delete (`isDeleted = 0`), but not a local-only "Delete for me" hide — that's a separate
     * table this query can't see, so the extra `!it.isDeleted` filter here (post-`toConsoleMessage`,
     * which folds [hiddenIds] into that same flag) is what actually drops those, same as it would
     * render as a tombstone in the main conversation. */
    val starredMessages: Flow<List<ConsoleMessage>> = combine(
        messageDao.observeStarred(),
        partnerRepository.selfProfile,
        hiddenMessageDao.observeAllHiddenIds(),
    ) { messages, self, hiddenIds ->
        val hiddenIdSet = hiddenIds.toSet()
        messages.map { it.toConsoleMessage(selfPartnerId = self?.id, hiddenIds = hiddenIdSet) }.filter { !it.isDeleted }
    }

    /** Backs the Pinned messages screen — same shape/tombstone-exclusion as [starredMessages]. */
    val pinnedMessages: Flow<List<ConsoleMessage>> = combine(
        messageDao.observePinned(),
        partnerRepository.selfProfile,
        hiddenMessageDao.observeAllHiddenIds(),
    ) { messages, self, hiddenIds ->
        val hiddenIdSet = hiddenIds.toSet()
        messages.map { it.toConsoleMessage(selfPartnerId = self?.id, hiddenIds = hiddenIdSet) }.filter { !it.isDeleted }
    }

    /** Backs the "shared media" grid opened by tapping the partner's name in the conversation
     * header (`HomeScreen.kt`'s `TopAppBar` title) — every message with a non-null
     * [ConsoleMessage.attachment], newest first (the opposite of [conversation]'s chronological
     * order), matching how WhatsApp/Signal order their own media grids. Derived from [conversation]
     * rather than a new DAO query, since [conversation] already folds in the same self/hiddenIds/
     * tombstone logic every other screen here relies on — no reason to duplicate it. */
    val conversationMedia: Flow<List<ConsoleMessage>> = combine(
        messageDao.observeWithAttachments(),
        selfIdFlow,
        hiddenMessageDao.observeAllHiddenIds(),
    ) { messages, selfId, hiddenIds ->
        val hiddenIdSet = hiddenIds.toSet()
        messages.map { it.toConsoleMessage(selfPartnerId = selfId, hiddenIds = hiddenIdSet) }
            .filter { it.attachment != null && !it.isDeleted }
    }.flowOn(Dispatchers.Default)

    /** Runs on construction and again on every `webSocketClient.connected` — the WebSocket's own
     * doc comment covers why a resync is needed on every reconnect, not just once: a message
     * sent while this device's console was closed reaches neither channel otherwise.
     *
     * Two bounded, cheap steps once there's already a local cache to build on — replacing what
     * used to be an unconditional walk back through up to [MAX_SYNC_PAGES] worth of history (500
     * messages) *from scratch on every single sync*, whether or not anything had actually changed:
     *  - [syncNewMessages]: anything created after the newest message already cached locally, an
     *    `after=`-bounded walk forward with no fixed page cap (there's no way to know in advance
     *    how many might be waiting, though in practice it's almost always well under one page).
     *  - [syncRecentTopUp]: a single most-recent page re-fetched by `before=`, to catch edits/
     *    pins/stars/reactions on messages *already* cached locally that changed while this device
     *    was offline — `after=` alone can't see those, since none of those change a message's
     *    `created_at`. Deliberately bounded to one page rather than [MAX_SYNC_PAGES]: a change to
     *    something older than the most recent ~100 messages is a rare enough edge case that it's
     *    not worth a heavier fetch on every single sync for it — the old fixed 5-page walk never
     *    reliably covered arbitrarily-old history either, just less rarely.
     *
     * Falls back to a real, [MAX_SYNC_PAGES]-bounded full history walk ([syncFullHistory]) only
     * when there's no local cache at all yet (fresh pairing / fresh install) — there's nothing
     * "recent" to top up in that case, and this is the one situation that actually needs real
     * initial history from the server.
     *
     * Deleted messages are included in every response (content scrubbed server-side unless this
     * device's user sent them), so a delete — or an "Undo Delete" — the partner made while this
     * device was offline is picked up here too: by [syncChanges] for any cached message, whatever
     * its age. [applyRemoteMessage]'s stale-write guard keeps an older copy from undoing either. */
    suspend fun syncConversation() {
        partnerRepository.ensureSelfProfileExists()
        val newestLocalEpochMillis = messageDao.newestMessageTimestamp()
        if (newestLocalEpochMillis == null) {
            syncFullHistory()
            return
        }
        // Read before syncNewMessages — new messages carry fresh updated_at values that would
        // otherwise push the cursor past changes to older messages that haven't been fetched yet.
        val changesCursor = messageDao.newestServerUpdatedAt()
        syncNewMessages(newestLocalEpochMillis)
        if (changesCursor != null) syncChanges(changesCursor - CHANGES_CURSOR_OVERLAP_MILLIS)
        syncRecentTopUp()
    }

    /** Called from an FCM `message_new` push while the console is closed — pulls just the new
     * messages into Room right then, so opening the app shows them instantly (WhatsApp/Signal
     * behaviour) instead of fetching them only once the console reconnects. One cheap `after=`
     * request; media downloads continue in the background. */
    suspend fun syncFromPush() {
        val newest = messageDao.newestMessageTimestamp() ?: return
        syncNewMessages(newest)
    }

    /** Catches deletes/restores/edits made to *already-cached* messages of any age while this
     * device was offline — [syncRecentTopUp] only re-checks the newest page. Walks forward by the
     * server's `updated_at`. The cursor is backed off by [CHANGES_CURSOR_OVERLAP_MILLIS] since a
     * live WS event can land a row slightly out of order; re-applying a few rows is harmless. */
    private suspend fun syncChanges(sinceEpochMillis: Long) {
        var changedAfter = sinceEpochMillis.toIsoDateTimeString()
        while (true) {
            val page = runCatching { messagesApi.list(changedAfter = changedAfter, limit = PAGE_SIZE) }.getOrNull() ?: return
            if (page.isEmpty()) return
            applyRemoteMessagesInOrder(page)
            // The server's own string verbatim (microsecond precision) rather than a re-rendered
            // epoch-millis value, so a full page can never re-request itself.
            changedAfter = page.mapNotNull { it.updatedAt }.maxByOrNull { it.isoDateTimeToEpochMillis() } ?: return
            if (page.size < PAGE_SIZE) return
        }
    }

    private suspend fun syncFullHistory() {
        var before: String? = null
        repeat(MAX_SYNC_PAGES) {
            val page = runCatching { messagesApi.list(before = before, limit = PAGE_SIZE) }.getOrNull() ?: return
            if (page.isEmpty()) return
            applyRemoteMessagesInOrder(page)
            before = page.minOf { it.createdAt }
            if (page.size < PAGE_SIZE) return
        }
    }

    private suspend fun syncNewMessages(sinceEpochMillis: Long) {
        var after = sinceEpochMillis.toIsoDateTimeString()
        while (true) {
            val page = runCatching { messagesApi.list(after = after, limit = PAGE_SIZE) }.getOrNull() ?: return
            if (page.isEmpty()) return
            applyRemoteMessagesInOrder(page)
            after = page.maxOf { it.createdAt }
            if (page.size < PAGE_SIZE) return
        }
    }

    private suspend fun syncRecentTopUp() {
        val page = runCatching { messagesApi.list(limit = PAGE_SIZE) }.getOrNull() ?: return
        applyRemoteMessagesInOrder(page)
    }

    /** One "load earlier" page, resumable from wherever local history currently ends (Room's own
     * oldest cached row), rather than [syncConversation]'s fixed cap starting over from "now" —
     * two callers share this: `HomeViewModel.loadOlderMessages` (a user scrolling to the top of
     * the Messages list) and [backfillFullHistoryIfNeeded] (the automatic background walk to the
     * start of history), serialized against each other by [loadOlderMutex] so they can't race each
     * other's reads of [MessageDao.oldestMessageTimestamp]. Unlike [syncConversation]'s per-page
     * `runCatching`, a failed request here throws normally so the caller's own error handling
     * (a Toast for the manual case, a silent leave-the-backfill-flag-false for the automatic one)
     * surfaces it, rather than failing silently. Returns whether a full page came back — a
     * short/empty page means local history has caught up with the start of the conversation. */
    suspend fun loadOlderMessages(): Boolean {
        // Local first: with the full history mirrored (backfill), scrolling up is almost always
        // just widening the Room window — instant, no network.
        val localCount = messageDao.count()
        if (localCount > conversationWindow.value) {
            conversationWindow.update { it + WINDOW_STEP }
            return true
        }
        val hasMore = fetchOlderPageFromServer()
        conversationWindow.update { it + WINDOW_STEP }
        return hasMore
    }

    /** The network half of [loadOlderMessages] — also the background backfill's page step. */
    private suspend fun fetchOlderPageFromServer(): Boolean = loadOlderMutex.withLock {
        val oldestEpochMillis = messageDao.oldestMessageTimestamp() ?: return@withLock false
        val page = messagesApi.list(before = oldestEpochMillis.toIsoDateTimeString(), limit = PAGE_SIZE)
        applyRemoteMessagesInOrder(page)
        page.size >= PAGE_SIZE
    }

    /** [MessageEntity.replyToId] is a self-referencing foreign key onto `messages.id` — so a
     * reply can only be upserted once the message it replies to already exists locally. Both
     * [syncConversation] and [loadOlderMessages] fetch pages newest-first (the `before=` cursor
     * walk), which is the wrong order for that constraint: within a page, a reply almost always
     * sits *before* the message it replies to (replies are, by definition, never older than their
     * parent). Sorting each page oldest-first before applying fixes the common case outright.
     *
     * It can't fix every case, though — a reply whose parent fell on an *earlier, not-yet-fetched*
     * page (or outside [MAX_SYNC_PAGES] entirely) still has no local parent to satisfy the
     * constraint no matter what order this page is processed in. [runCatching] around each
     * individual apply is what actually prevents a crash there: previously, one such message threw
     * an uncaught `SQLiteConstraintException` out of the whole `forEach`, which — since every
     * caller of [syncConversation]/[loadOlderMessages] is itself fire-and-forget with no exception
     * handler of its own (`init`'s `scope.launch { }`, the WebSocket reconnect collector) — crashed
     * the entire app, reliably, on every single console open once any reply existed in the
     * conversation at all. A message that fails to apply here just stays out of date until a later
     * resync (its parent will very likely exist locally by then), the same "best-effort, retried
     * next time" tradeoff already made for the page fetch itself failing outright. */
    private suspend fun applyRemoteMessagesInOrder(page: List<MessageOutDto>) {
        if (page.isEmpty()) return
        val sorted = page.sortedBy { it.createdAt }
        // The whole page in ONE transaction → one Room invalidation → one UI re-query, instead of
        // one per message (a 100-message top-up used to trigger 100 back-to-back re-queries). If
        // any row fails (e.g. a reply whose parent isn't cached yet) the transaction rolls back
        // and the page is re-applied row by row, keeping the old best-effort semantics.
        val applied = try {
            database.withTransaction { sorted.mapNotNull { applyRemoteMessageLocal(it) } }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            sorted.mapNotNull { dto -> runCatching { database.withTransaction { applyRemoteMessageLocal(dto) } }.getOrNull() }
        }
        applied.forEach { launchMediaFetch(it) }
    }

    /** Inserts a local, [MessageDeliveryState.SENDING] row immediately — keyed by the same id
     * sent as `client_message_id` — so the message shows up in the conversation the instant it's
     * submitted rather than only once the server round-trip completes (previously the composer
     * looked like it had done nothing until the network call finished). On success
     * [applyRemoteMessage] reconciles the pending row with the real, server-assigned one (see
     * [MessageDao.replacePending] for why that's a single transaction rather than a delete here
     * followed by a separate upsert); on failure it's left in place but marked
     * [MessageDeliveryState.FAILED] so the UI can show a "not sent" indicator instead of the
     * message just vanishing. */
    suspend fun sendText(body: String, reply: ReplyRef?) {
        val selfId = partnerRepository.ensureSelfProfileExists()
        val pendingId = UUID.randomUUID().toString()
        messageDao.insert(
            MessageEntity(
                id = pendingId,
                senderId = selfId,
                body = body,
                replyToId = reply?.messageId,
                sentAtEpochMillis = System.currentTimeMillis(),
                editedAtEpochMillis = null,
                deliveryState = MessageDeliveryState.SENDING,
                replyToMediaGroupId = reply?.mediaGroupId,
            ),
        )
        trackingActiveSend(pendingId) { performTextSend(pendingId, body, reply) }
    }

    private suspend fun performTextSend(pendingId: String, body: String, reply: ReplyRef?) {
        try {
            val response = consoleApiCall {
                messagesApi.send(
                    MessageCreateDto(
                        type = MessageTypeDto.TEXT,
                        body = body,
                        replyToId = reply?.messageId,
                        clientMessageId = pendingId,
                        replyToMediaGroupId = reply?.mediaGroupId,
                    ),
                )
            }
            applyRemoteMessage(response)
        } catch (e: Exception) {
            messageDao.setDeliveryState(pendingId, MessageDeliveryState.FAILED)
            throw e
        }
    }

    /** A single ordinary image message — the shape a GIF, sticker or exported chart is sent as. */
    suspend fun sendImage(sourceUri: Uri, reply: ReplyRef?, body: String? = null) =
        sendMedia(listOf(OutgoingMedia(sourceUri, MessageAttachmentKind.IMAGE, body)), reply)

    /** Sends one or more photos/videos/documents, each with its own optional text. 2+ items share
     * a fresh `mediaGroupId`, so the chat shows them as one album.
     *
     * Everything is copied into private storage first, then all the local
     * [MessageDeliveryState.SENDING] rows appear at once, in the picked order, and only then do
     * the uploads start — same "show it now, reconcile later" shape as [sendText]. Uploads run one
     * after another so the server stores them in that same order (it orders by arrival, and a
     * small photo would otherwise overtake a large video). An item that can't be copied or
     * uploaded doesn't stop the others: a failed upload is left [MessageDeliveryState.FAILED] for
     * [resendMessage], and the first error is rethrown at the end.
     *
     * Runs in the app-lifetime [scope] from the start, for the same reason as [trackingActiveSend]. */
    suspend fun sendMedia(items: List<OutgoingMedia>, reply: ReplyRef?) {
        scope.async {
            var firstError: Exception? = null
            val selfId = partnerRepository.ensureSelfProfileExists()
            val prepared = items.mapNotNull { item ->
                try {
                    prepareMedia(item).also { mediaStorage.deleteCameraCapture(item.uri) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (firstError == null) firstError = e
                    null
                }
            }
            val groupId = if (prepared.size > 1) UUID.randomUUID().toString() else null
            val pendingIds = prepared.map { it.attachment.messageId }
            // All of them up front: one still waiting its turn behind a slow upload is in flight
            // too, and must not be swept to FAILED.
            activeSendIdsMutex.withLock { activeSendIds.addAll(pendingIds) }
            try {
                val now = System.currentTimeMillis()
                database.withTransaction {
                    prepared.forEachIndexed { index, media ->
                        messageDao.insert(
                            MessageEntity(
                                id = media.attachment.messageId,
                                senderId = selfId,
                                body = media.body,
                                replyToId = reply?.messageId,
                                // 1ms apart, so the rows keep the picked order.
                                sentAtEpochMillis = now + index,
                                editedAtEpochMillis = null,
                                deliveryState = MessageDeliveryState.SENDING,
                                mediaGroupId = groupId,
                                replyToMediaGroupId = reply?.mediaGroupId,
                            ),
                        )
                        attachmentDao.insert(media.attachment)
                    }
                }
                prepared.forEach { media ->
                    val id = media.attachment.messageId
                    try {
                        performAttachmentSend(id, media.attachment, media.body, reply, groupId)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        if (firstError == null) firstError = e
                    } finally {
                        activeSendIdsMutex.withLock { activeSendIds.remove(id) }
                    }
                }
            } finally {
                activeSendIdsMutex.withLock { activeSendIds.removeAll(pendingIds.toSet()) }
            }
            firstError?.let { throw it }
        }.await()
    }

    /** One item copied into private storage and ready to send — [attachment] already carries the
     * pending message's id. */
    private class PreparedMedia(val attachment: AttachmentEntity, val body: String?)

    private suspend fun prepareMedia(item: OutgoingMedia): PreparedMedia {
        val attachmentId = UUID.randomUUID().toString()
        val pendingId = UUID.randomUUID().toString()
        val attachment = when (item.kind) {
            MessageAttachmentKind.IMAGE -> {
                val copied = mediaStorage.copyImageToPrivateStorage(item.uri)
                AttachmentEntity(
                    id = attachmentId,
                    messageId = pendingId,
                    attachmentKind = "IMAGE",
                    filePath = copied.filePath,
                    mimeType = copied.mimeType,
                    widthPx = copied.widthPx,
                    heightPx = copied.heightPx,
                    sizeBytes = copied.sizeBytes,
                )
            }
            // The sender already has the full video/document on disk, so its local path is filled
            // in right away — no reason to make them re-download their own send.
            MessageAttachmentKind.VIDEO -> {
                val copied = mediaStorage.copyVideoToPrivateStorage(item.uri)
                val probe = mediaStorage.probeVideoDurationAndThumbnail(copied.filePath)
                AttachmentEntity(
                    id = attachmentId,
                    messageId = pendingId,
                    attachmentKind = "VIDEO",
                    filePath = probe.thumbnailFilePath ?: copied.filePath,
                    mimeType = copied.mimeType,
                    widthPx = probe.thumbnailWidthPx,
                    heightPx = probe.thumbnailHeightPx,
                    sizeBytes = copied.sizeBytes,
                    durationMs = probe.durationMs,
                    localVideoFilePath = copied.filePath,
                )
            }
            MessageAttachmentKind.DOCUMENT -> {
                val copied = mediaStorage.copyDocumentToPrivateStorage(item.uri)
                AttachmentEntity(
                    id = attachmentId,
                    messageId = pendingId,
                    attachmentKind = "DOCUMENT",
                    filePath = "",
                    mimeType = copied.mimeType,
                    widthPx = null,
                    heightPx = null,
                    sizeBytes = copied.sizeBytes,
                    originalFilename = copied.originalFilename,
                    localDocumentFilePath = copied.filePath,
                )
            }
        }
        return PreparedMedia(attachment, item.body?.trim()?.takeIf { it.isNotEmpty() })
    }

    /** Uploads and sends one pending row's already-copied file — shared by [sendMedia] and
     * [resendMessage], so a retry can never drop something (text, album, reply) the first attempt
     * had. */
    private suspend fun performAttachmentSend(
        pendingId: String,
        attachment: AttachmentEntity,
        body: String?,
        reply: ReplyRef?,
        mediaGroupId: String?,
    ) {
        when (attachment.attachmentKind) {
            "VIDEO" -> {
                val videoPath = attachment.localVideoFilePath
                if (videoPath == null) {
                    // Shouldn't happen for this device's own sent video (see
                    // AttachmentEntity.localVideoFilePath's doc comment) — nothing local to
                    // upload, so leave it FAILED rather than crash.
                    messageDao.setDeliveryState(pendingId, MessageDeliveryState.FAILED)
                } else {
                    performVideoSend(
                        pendingId,
                        videoPath,
                        // filePath equals the video path itself when there was no separate
                        // thumbnail image (see prepareMedia).
                        attachment.filePath.takeIf { it != videoPath },
                        attachment.mimeType,
                        attachment.durationMs,
                        reply,
                        mediaGroupId,
                        body,
                    )
                }
            }
            "DOCUMENT" -> {
                val documentPath = attachment.localDocumentFilePath
                if (documentPath == null) {
                    messageDao.setDeliveryState(pendingId, MessageDeliveryState.FAILED)
                } else {
                    performDocumentSend(
                        pendingId, documentPath, attachment.mimeType, attachment.originalFilename, reply, mediaGroupId, body,
                    )
                }
            }
            else -> performImageSend(pendingId, attachment.filePath, attachment.mimeType, reply, mediaGroupId, body)
        }
    }

    private suspend fun performImageSend(
        pendingId: String,
        filePath: String,
        mimeType: String,
        reply: ReplyRef?,
        mediaGroupId: String?,
        body: String?,
    ) {
        try {
            val asset = mediaStorage.uploadToServer(filePath, mimeType, MediaCategoryDto.MESSAGE_IMAGE)
            val response = consoleApiCall {
                messagesApi.send(
                    MessageCreateDto(
                        type = MessageTypeDto.IMAGE,
                        body = body,
                        mediaId = asset.id,
                        replyToId = reply?.messageId,
                        clientMessageId = pendingId,
                        mediaGroupId = mediaGroupId,
                        replyToMediaGroupId = reply?.mediaGroupId,
                    ),
                )
            }
            finalizeMediaSend(pendingId, response) {
                attachmentDao.reattachToConfirmedMessage(pendingId, response.id, asset.id)
            }
        } catch (e: Exception) {
            messageDao.setDeliveryState(pendingId, MessageDeliveryState.FAILED)
            throw e
        }
    }

    /** Shared by every media send path ([sendMedia]/[sendVoiceNote]) —
     * reconciles the optimistic [MessageDeliveryState.SENDING] row + its attachment/voice-note row
     * with the confirmed server response, as one transaction: upsert the confirmed message, then
     * [reattachChild] (repointing the attachment/voice-note's `messageId` — and, for attachments,
     * filling in the now-known `mediaId` — onto the confirmed id), then finally delete the old
     * pending message row. That order matters: the child row must be repointed onto the confirmed
     * message id *before* the pending row is deleted, since [AttachmentEntity]/[VoiceNoteEntity]
     * both `ON DELETE CASCADE` off `messages.id` — deleting the pending row first would cascade-
     * delete the child along with it. Doing all of this as one transaction (rather than 3 separate
     * statements) means `observeConversation()`'s Flow only ever emits the final state — there's
     * no window where a query result briefly has the confirmed message with no attachment at all,
     * which is what a delete-then-reinsert approach would otherwise show as a second, shorter-lived
     * flicker (the image/video/document itself disappearing and reappearing) even after fixing the
     * whole-message-row flicker [MessageDao.replacePending] handles. */
    private suspend fun finalizeMediaSend(pendingId: String, response: MessageOutDto, reattachChild: suspend () -> Unit) {
        database.withTransaction {
            messageDao.upsert(response.toMessageEntity())
            reattachChild()
            if (pendingId != response.id) messageDao.deleteById(pendingId)
        }
    }

    /** Re-attempts a [MessageDeliveryState.FAILED] send from its already-persisted local copy —
     * the text body, or, for media, the very file [sendMedia]/
     * [sendVoiceNote] already copied into permanent private storage *before* the original upload
     * was ever attempted, so it's still there after a failure; nothing is re-fetched from
     * wherever the user originally picked it from. Reuses [messageId] itself as the
     * `client_message_id` on the retry, the same id the row already has, so
     * [applyRemoteMessage]/[MessageDao.replacePending]'s existing reconciliation just works, with
     * no risk of a duplicate row. A no-op if the message isn't actually FAILED right now (e.g. a
     * stale double-tap of "Retry send" while a previous retry is still in flight) or no longer
     * exists (deleted meanwhile). Backs the message context menu's "Retry send" item, the only
     * item shown for a FAILED message (`HomeScreen.MessageContextMenuItems`). */
    suspend fun resendMessage(messageId: String) {
        val message = messageDao.getById(messageId) ?: return
        if (message.deliveryState != MessageDeliveryState.FAILED) return
        messageDao.setDeliveryState(messageId, MessageDeliveryState.SENDING)
        trackingActiveSend(messageId) {
            val attachment = attachmentDao.getForMessage(messageId)
            val voiceNote = voiceNoteDao.getForMessage(messageId)
            val pollOptions = pollOptionDao.getForMessage(messageId)
            val reply = message.replyToId?.let { ReplyRef(it, message.replyToMediaGroupId) }
            when {
                attachment != null -> performAttachmentSend(messageId, attachment, message.body, reply, message.mediaGroupId)
                voiceNote != null -> performVoiceNoteSend(messageId, voiceNote.filePath, voiceNote.durationMillis, reply)
                message.locationLat != null && message.locationLng != null ->
                    performLocationSend(messageId, message.locationLat, message.locationLng, reply)
                // Checked before the plain-text fallback below: a poll's question is its body too.
                pollOptions.isNotEmpty() -> performPollSend(
                    messageId,
                    message.body.orEmpty(),
                    pollOptions.map { it.optionText },
                    message.pollAllowsMultiple,
                    reply,
                )
                message.body != null -> performTextSend(messageId, message.body, reply)
                else -> messageDao.setDeliveryState(messageId, MessageDeliveryState.FAILED)
            }
        }
    }

    /** Resolves a message that's been stuck in [MessageDeliveryState.SENDING] since before the
     * app process that was sending it disappeared (killed, crashed, phone rebooted) mid-send —
     * normally the `catch` block in each `performXSend`/[resendMessage] marks a failed send
     * FAILED itself, but that never runs if the process is gone first, leaving a silent,
     * permanent "still sending" ghost: no error shown, no way to retry it.
     *
     * Deliberately called *after* [syncConversation] both at `init` and on every reconnect (both
     * already re-run there for the same "network just came back" reasoning
     * [backfillFullHistoryIfNeeded] already leans on) — sync/the WebSocket's own events are what
     * actually reconcile a message that *did* reach the server (see [applyRemoteMessage]'s doc
     * comment on that exact case), so running this after gives a genuinely-successful-but-
     * unconfirmed send every chance to be recognized as such first, instead of this guessing
     * wrong from elapsed time alone. [activeSendIds] is the other half of that same "don't guess
     * wrong" concern — for a send this process itself still has genuinely in flight right now
     * (e.g. a large upload that outlives a brief reconnect). Also polled on a plain 1-minute timer
     * (see `init`) so a message isn't stuck waiting for the next reconnect while the app stays
     * open on a stable connection the whole time. */
    private suspend fun sweepStaleSendingMessages() {
        val cutoff = System.currentTimeMillis() - STALE_SENDING_THRESHOLD_MILLIS
        messageDao.markStaleSendingAsFailed(cutoff, activeSendIdsSnapshot())
    }

    /** Same optimistic [MessageDeliveryState.SENDING] placeholder as [sendText] — the coordinates
     * are stored on the pending row itself ([MessageEntity.locationLat]/[MessageEntity.locationLng]),
     * so it renders as a location bubble immediately and, if the send fails, stays as a FAILED
     * "not sent" bubble that [resendMessage] can retry from those same stored coordinates (rather
     * than the message silently never appearing, as before). */
    suspend fun sendLocation(lat: Double, lng: Double, reply: ReplyRef?) {
        val selfId = partnerRepository.ensureSelfProfileExists()
        val pendingId = UUID.randomUUID().toString()
        messageDao.insert(
            MessageEntity(
                id = pendingId,
                senderId = selfId,
                body = null,
                replyToId = reply?.messageId,
                sentAtEpochMillis = System.currentTimeMillis(),
                editedAtEpochMillis = null,
                deliveryState = MessageDeliveryState.SENDING,
                locationLat = lat,
                locationLng = lng,
                replyToMediaGroupId = reply?.mediaGroupId,
            ),
        )
        trackingActiveSend(pendingId) { performLocationSend(pendingId, lat, lng, reply) }
    }

    private suspend fun performLocationSend(pendingId: String, lat: Double, lng: Double, reply: ReplyRef?) {
        try {
            val response = consoleApiCall {
                messagesApi.send(
                    MessageCreateDto(
                        type = MessageTypeDto.LOCATION,
                        locationLat = lat,
                        locationLng = lng,
                        replyToId = reply?.messageId,
                        clientMessageId = pendingId,
                        replyToMediaGroupId = reply?.mediaGroupId,
                    ),
                )
            }
            applyRemoteMessage(response)
        } catch (e: Exception) {
            messageDao.setDeliveryState(pendingId, MessageDeliveryState.FAILED)
            throw e
        }
    }

    suspend fun exportImage(attachment: MessageAttachment, destinationUri: Uri) =
        mediaStorage.exportToDocument(attachment.filePath, destinationUri)

    /** [attachment.filePath] is only ever the poster thumbnail for a video — the real bytes to
     * export live at [MessageAttachment.localVideoFilePath], which the caller must ensure is
     * non-null first (see `HomeViewModel.ensureVideoDownloaded`); the video viewer only ever
     * offers this once playback has already required a local copy to exist. */
    suspend fun exportVideo(attachment: MessageAttachment, destinationUri: Uri) {
        val localPath = requireNotNull(attachment.localVideoFilePath) { "video not downloaded yet" }
        mediaStorage.exportToDocument(localPath, destinationUri)
    }

    /** Same "insert the SENDING placeholder + its child row before the upload starts" shape as
     * [sendMedia] — the recording is already finished and on disk by the time this is called, so
     * there's nothing left to wait on locally before showing it. */
    suspend fun sendVoiceNote(filePath: String, durationMillis: Long, reply: ReplyRef?) {
        val selfId = partnerRepository.ensureSelfProfileExists()
        val pendingId = UUID.randomUUID().toString()
        messageDao.insert(
            MessageEntity(
                id = pendingId,
                senderId = selfId,
                body = null,
                replyToId = reply?.messageId,
                sentAtEpochMillis = System.currentTimeMillis(),
                editedAtEpochMillis = null,
                deliveryState = MessageDeliveryState.SENDING,
                replyToMediaGroupId = reply?.mediaGroupId,
            ),
        )
        voiceNoteDao.insert(
            VoiceNoteEntity(id = UUID.randomUUID().toString(), messageId = pendingId, filePath = filePath, durationMillis = durationMillis),
        )
        trackingActiveSend(pendingId) { performVoiceNoteSend(pendingId, filePath, durationMillis, reply) }
    }

    private suspend fun performVoiceNoteSend(pendingId: String, filePath: String, durationMillis: Long, reply: ReplyRef?) {
        try {
            val asset = mediaStorage.uploadToServer(
                filePath,
                "audio/mp4",
                MediaCategoryDto.MESSAGE_VOICE,
                durationMs = durationMillis.toInt(),
            )
            val response = consoleApiCall {
                messagesApi.send(
                    MessageCreateDto(
                        type = MessageTypeDto.VOICE,
                        mediaId = asset.id,
                        replyToId = reply?.messageId,
                        clientMessageId = pendingId,
                        replyToMediaGroupId = reply?.mediaGroupId,
                    ),
                )
            }
            finalizeMediaSend(pendingId, response) {
                voiceNoteDao.reattachToConfirmedMessage(pendingId, response.id)
            }
        } catch (e: Exception) {
            messageDao.setDeliveryState(pendingId, MessageDeliveryState.FAILED)
            throw e
        }
    }

    /** The poster-frame thumbnail is uploaded *first* (the server never generates one — no ffmpeg
     * dependency, see `media_service.py`'s own comment) so its asset id can be attached to the
     * video asset's own upload (`thumbnailMediaId`). */
    private suspend fun performVideoSend(
        pendingId: String,
        videoFilePath: String,
        // Null means the poster-thumbnail probe produced nothing usable (rare) — the original
        // send already fell back to using the video's own frame as its "thumbnail" in that case
        // (see prepareMedia), and there's no second, separate image to upload.
        thumbnailFilePath: String?,
        mimeType: String,
        durationMs: Int?,
        reply: ReplyRef?,
        mediaGroupId: String?,
        body: String?,
    ) {
        try {
            val thumbnailAsset = thumbnailFilePath?.let { thumbPath ->
                mediaStorage.uploadToServer(thumbPath, "image/jpeg", MediaCategoryDto.MESSAGE_IMAGE)
            }
            val videoAsset = mediaStorage.uploadToServer(
                videoFilePath,
                mimeType,
                MediaCategoryDto.MESSAGE_VIDEO,
                durationMs = durationMs,
                thumbnailMediaId = thumbnailAsset?.id,
            )
            val response = consoleApiCall {
                messagesApi.send(
                    MessageCreateDto(
                        type = MessageTypeDto.VIDEO,
                        body = body,
                        mediaId = videoAsset.id,
                        replyToId = reply?.messageId,
                        clientMessageId = pendingId,
                        mediaGroupId = mediaGroupId,
                        replyToMediaGroupId = reply?.mediaGroupId,
                    ),
                )
            }
            finalizeMediaSend(pendingId, response) {
                attachmentDao.reattachToConfirmedMessage(pendingId, response.id, videoAsset.id)
            }
        } catch (e: Exception) {
            messageDao.setDeliveryState(pendingId, MessageDeliveryState.FAILED)
            throw e
        }
    }

    /** No-ops if [attachment]'s video bytes are already local (the sender's own row, or a
     * receiver who already tapped play once this session) — otherwise fetches them lazily via
     * [MediaStorage.downloadVideoToMediaDir], the one deliberate divergence from image/voice's
     * eager-download-on-receipt pattern (videos can be up to 150MB). */
    suspend fun downloadVideoIfNeeded(messageId: String, attachment: MessageAttachment): String {
        attachment.localVideoFilePath?.let { return it }
        val mediaId = requireNotNull(attachment.mediaId) { "video attachment missing mediaId" }
        val downloaded = mediaStorage.downloadVideoToMediaDir(mediaId, attachment.mimeType)
        attachmentDao.getForMessage(messageId)?.let { attachmentDao.updateLocalVideoPath(it.id, downloaded.filePath) }
        return downloaded.filePath
    }

    /** Simpler than [performVideoSend] — a document has no preview/thumbnail, just a single upload
     * with the picked file's real name attached. */
    private suspend fun performDocumentSend(
        pendingId: String,
        filePath: String,
        mimeType: String,
        originalFilename: String?,
        reply: ReplyRef?,
        mediaGroupId: String?,
        body: String?,
    ) {
        try {
            val asset = mediaStorage.uploadToServer(
                filePath,
                mimeType,
                MediaCategoryDto.MESSAGE_DOCUMENT,
                originalFilename = originalFilename,
            )
            val response = consoleApiCall {
                messagesApi.send(
                    MessageCreateDto(
                        type = MessageTypeDto.DOCUMENT,
                        body = body,
                        mediaId = asset.id,
                        replyToId = reply?.messageId,
                        clientMessageId = pendingId,
                        mediaGroupId = mediaGroupId,
                        replyToMediaGroupId = reply?.mediaGroupId,
                    ),
                )
            }
            finalizeMediaSend(pendingId, response) {
                attachmentDao.reattachToConfirmedMessage(pendingId, response.id, asset.id)
            }
        } catch (e: Exception) {
            messageDao.setDeliveryState(pendingId, MessageDeliveryState.FAILED)
            throw e
        }
    }

    /** Mirrors [downloadVideoIfNeeded] — a document can be arbitrarily large, so it's never
     * downloaded eagerly on receipt, only lazily when the Export button is tapped. */
    suspend fun downloadDocumentIfNeeded(messageId: String, attachment: MessageAttachment): String {
        attachment.localDocumentFilePath?.let { return it }
        val mediaId = requireNotNull(attachment.mediaId) { "document attachment missing mediaId" }
        val downloaded = mediaStorage.downloadDocumentToMediaDir(mediaId, attachment.mimeType)
        attachmentDao.getForMessage(messageId)?.let { attachmentDao.updateLocalDocumentPath(it.id, downloaded.filePath) }
        return downloaded.filePath
    }

    /** Mirrors [exportVideo] — the caller (`HomeViewModel.exportDocument`) must ensure
     * [MessageAttachment.localDocumentFilePath] is non-null first (via [downloadDocumentIfNeeded]). */
    suspend fun exportDocument(attachment: MessageAttachment, destinationUri: Uri) {
        val localPath = requireNotNull(attachment.localDocumentFilePath) { "document not downloaded yet" }
        mediaStorage.exportToDocument(localPath, destinationUri)
    }

    /** Changes a text message, or adds/changes/removes (empty [newBody]) the text of a
     * photo/video/document this user sent, whatever its age. */
    suspend fun editText(messageId: String, newBody: String) {
        val response = messageApiCall(messageId) { messagesApi.edit(messageId, MessageUpdateDto(newBody)) }
        applyRemoteMessage(response)
    }

    /** Same optimistic [MessageDeliveryState.SENDING] placeholder as [sendText]: the pending row
     * plus local [PollOptionEntity] rows (placeholder ids, no votes), inserted together so the poll
     * renders immediately — `HomeScreen` disables voting/closing until it's actually sent, since
     * those ids mean nothing to the server yet. On failure it stays as a FAILED "not sent" poll that
     * [resendMessage] retries from the stored question/options/[MessageEntity.pollAllowsMultiple].
     * [question] is carried as the message's own [MessageCreateDto.body], same as every other
     * message type's text — polls were never given a separate "title" field. */
    suspend fun sendPoll(question: String, options: List<String>, allowsMultiple: Boolean, reply: ReplyRef?) {
        val selfId = partnerRepository.ensureSelfProfileExists()
        val pendingId = UUID.randomUUID().toString()
        database.withTransaction {
            messageDao.insert(
                MessageEntity(
                    id = pendingId,
                    senderId = selfId,
                    body = question,
                    replyToId = reply?.messageId,
                    sentAtEpochMillis = System.currentTimeMillis(),
                    editedAtEpochMillis = null,
                    deliveryState = MessageDeliveryState.SENDING,
                    pollAllowsMultiple = allowsMultiple,
                    replyToMediaGroupId = reply?.mediaGroupId,
                ),
            )
            pollOptionDao.insertAll(
                options.mapIndexed { index, text ->
                    PollOptionEntity(
                        id = UUID.randomUUID().toString(),
                        messageId = pendingId,
                        optionText = text,
                        orderIndex = index,
                    )
                },
            )
        }
        trackingActiveSend(pendingId) { performPollSend(pendingId, question, options, allowsMultiple, reply) }
    }

    private suspend fun performPollSend(
        pendingId: String,
        question: String,
        options: List<String>,
        allowsMultiple: Boolean,
        reply: ReplyRef?,
    ) {
        try {
            val response = consoleApiCall {
                messagesApi.send(
                    MessageCreateDto(
                        type = MessageTypeDto.POLL,
                        body = question,
                        replyToId = reply?.messageId,
                        clientMessageId = pendingId,
                        replyToMediaGroupId = reply?.mediaGroupId,
                        poll = PollCreateDto(
                            options = options.map { PollOptionCreateDto(text = it) },
                            allowsMultiple = allowsMultiple,
                        ),
                    ),
                )
            }
            applyRemoteMessage(response)
        } catch (e: Exception) {
            messageDao.setDeliveryState(pendingId, MessageDeliveryState.FAILED)
            throw e
        }
    }

    /** [optionIds] is this device's complete current selection, not an incremental toggle — see
     * `PollVoteUpdateDto`'s own doc comment. Passing an empty list is a valid, ordinary way to
     * retract every vote. */
    suspend fun votePoll(messageId: String, optionIds: List<String>) {
        val response = messageApiCall(messageId) { messagesApi.votePoll(messageId, PollVoteUpdateDto(optionIds)) }
        applyRemoteMessage(response)
    }

    /** Poll creator only — the server 403s otherwise (`ForbiddenError`), surfaced the same way
     * every other [consoleApiCall] failure is. */
    suspend fun closePoll(messageId: String) {
        val response = messageApiCall(messageId) { messagesApi.closePoll(messageId) }
        applyRemoteMessage(response)
    }

    /** "Delete for both" — sender only, confirmed messages only (the UI never offers it on a
     * SENDING/FAILED row). The server keeps the content (for [restoreMessage]) and returns this
     * device's own view of it, applied like any other server copy so its bumped `updated_at`
     * locks out older copies (see [applyRemoteMessage]). Local media is kept too, so an undo is
     * instant. */
    suspend fun deleteMessage(messageId: String) {
        val response = try {
            messageApiCall(messageId) {
                val result = messagesApi.delete(messageId)
                if (!result.isSuccessful) throw HttpException(result)
                result.body()
            }
        } catch (e: ConsoleApiException) {
            // Already gone server-side — messageApiCall has made it a tombstone here too, which is
            // exactly what the user asked for, so this isn't an error worth a toast.
            if (e.httpStatusCode == HTTP_NOT_FOUND) return
            throw e
        }
        // No body: a server predating content-keeping deletes (204). The delete still happened.
        if (response != null) applyRemoteMessage(response) else markDeletedLocally(messageId)
    }

    /** [consoleApiCall] for a call that targets one existing message. A 404 there means the server
     * no longer has it as a live message (deleted while this device missed it — e.g. a delete
     * whose response was lost, or one made under an older server/app build). Rather than leave a
     * bubble that looks normal but fails every action with "message not found", it's turned into
     * a tombstone on the spot; the error is still rethrown so the caller's toast explains why. */
    private suspend fun <T> messageApiCall(messageId: String, block: suspend () -> T): T = try {
        consoleApiCall(block)
    } catch (e: ConsoleApiException) {
        if (e.httpStatusCode == HTTP_NOT_FOUND) markDeletedLocally(messageId)
        throw e
    }

    /** Local-only "the server says this is deleted" — never for a SENDING/FAILED row, whose
     * 404 just means it was never confirmed in the first place, not that it was deleted. */
    private suspend fun markDeletedLocally(messageId: String) {
        val message = messageDao.getById(messageId) ?: return
        if (message.deliveryState == MessageDeliveryState.SENDING || message.deliveryState == MessageDeliveryState.FAILED) return
        messageDao.softDelete(messageId)
        if (message.senderId != partnerRepository.ensureSelfProfileExists()) dropLocalMedia(messageId)
    }

    /** "Undo Delete" for a "Delete for both" (from its tombstone or from a soft-restored bubble)
     * — restores it for both partners, and drops any soft-restore marker since it's no longer
     * needed. Ticks come back on their own: the server never clears read/delivered times. */
    suspend fun restoreMessage(messageId: String) {
        val response = consoleApiCall { messagesApi.restore(messageId) }
        applyRemoteMessage(response)
        softRestoredMessageDao.remove(messageId)
    }

    /** "Undo Delete (Soft)" — shows the sender's own "Delete for both" message again on this
     * device only; it stays deleted for the partner. Purely local. */
    suspend fun softRestore(messageId: String) {
        softRestoredMessageDao.add(SoftRestoredMessageEntity(messageId))
    }

    /** "Delete for me" — purely local, works on ANY message (yours or your partner's), never
     * touches the server or notifies the partner in any way. Renders with the exact same
     * tombstone [deleteMessage] produces (see [toConsoleMessage]'s `hiddenIds` check), but the
     * real content stays intact in the partner's copy and in this device's own DB — only the
     * `hidden_messages` marker row is new. Local media is kept so [undoHideForMe] is instant. */
    suspend fun hideForMe(messageId: String) {
        hiddenMessageDao.hide(HiddenMessageEntity(messageId))
    }

    /** Bulk version, for multi-select. */
    suspend fun hideForMeBulk(messageIds: List<String>) {
        hiddenMessageDao.hideAll(messageIds.map { HiddenMessageEntity(it) })
    }

    /** "Undo Delete" on a "Delete for me" tombstone — own or partner's message. */
    suspend fun undoHideForMe(messageId: String) {
        hiddenMessageDao.unhide(messageId)
    }

    /** Frees a *partner's* "Delete for both" message's attachment/voice-note files and drops
     * their rows — this device can't undo that delete, so there's no reason to keep the bytes.
     * Dropping the rows (not just the files) is what lets a later "Undo Delete" from the partner
     * re-download them: [applyRemoteMessage] only downloads when no row exists yet. Safe to do
     * unconditionally: "Save to Vault" and Export both already write independent physical copies
     * (see [MediaStorage.exportToDocument]) — this can never touch either. */
    private suspend fun dropLocalMedia(messageId: String) {
        attachmentDao.getForMessage(messageId)?.let { attachment ->
            listOfNotNull(
                attachment.filePath.takeIf { it.isNotBlank() },
                attachment.localVideoFilePath,
                attachment.localDocumentFilePath,
            ).forEach { mediaStorage.deleteFile(it) }
            attachmentDao.deleteForMessage(messageId)
        }
        voiceNoteDao.getForMessage(messageId)?.let {
            mediaStorage.deleteFile(it.filePath)
            voiceNoteDao.deleteForMessage(messageId)
        }
    }

    /** The "Delete data" action for Messages in Settings — a genuine hard wipe of the entire
     * conversation for both partners, mirrors `message_service.wipe_conversation` on the
     * server. The existing single-message [deleteMessage] is unchanged (still sender-scoped
     * soft-delete with a tombstone) — this only affects the bulk action. */
    suspend fun wipeConversation() {
        consoleApiCall { messagesApi.deleteAllMine() }
        clearLocalConversation()
    }

    /** Removes every message row (Room's `@ForeignKey(onDelete = CASCADE)` on
     * [ReactionEntity]/[AttachmentEntity]/[VoiceNoteEntity] cleans those automatically) plus the
     * attachment/voice-note files those rows pointed at, which the cascade can't touch — files
     * have to be snapshotted *before* the delete or their paths are gone. Shared by this
     * device's own [wipeConversation] trigger and the `"message.bulk_deleted"` WS handler below,
     * since the partner's device needs the exact same local cleanup. */
    private suspend fun clearLocalConversation() {
        val attachmentSnapshot = attachmentDao.getAllSnapshot()
        // filePath covers the image case and (for video) the thumbnail, but is unused (blank)
        // for document rows — localVideoFilePath/localDocumentFilePath are each a second,
        // separate file on disk that only some rows even have, so they need their own
        // null-filtered passes rather than being folded into the same .map { it.filePath }.
        val filePaths = attachmentSnapshot.map { it.filePath }.filter { it.isNotBlank() } +
            attachmentSnapshot.mapNotNull { it.localVideoFilePath } +
            attachmentSnapshot.mapNotNull { it.localDocumentFilePath } +
            voiceNoteDao.getAllSnapshot().map { it.filePath }
        messageDao.deleteAll()
        hiddenMessageDao.deleteAll()
        softRestoredMessageDao.deleteAll()
        filePaths.forEach { mediaStorage.deleteFile(it) }
    }

    /** The Messages header icon's "I'm online" ping — a manual, one-off push telling the partner
     * this device is available right now, distinct from the automatic online/last-seen presence
     * already shown under their name (see `HomeScreen.presenceSubtitle`). Purely a fire-and-forget
     * network call: nothing local to update, since this device isn't the one whose state changed.
     * Cooldown enforcement (15 minutes) is the server's job (`ConsoleApiException.httpStatusCode
     * == 429`); the caller is responsible for not re-enabling its own button before then. */
    suspend fun sendOnlinePing() {
        consoleApiCall { messagesApi.notifyOnline() }
    }

    suspend fun setStarred(messageId: String, starred: Boolean) {
        if (starred) messageApiCall(messageId) { messagesApi.star(messageId) } else messageApiCall(messageId) { messagesApi.unstar(messageId) }
        messageDao.setStarred(messageId, starred)
    }

    suspend fun setPinned(messageId: String, pinned: Boolean) {
        val response = if (pinned) messageApiCall(messageId) { messagesApi.pin(messageId) } else messageApiCall(messageId) { messagesApi.unpin(messageId) }
        applyRemoteMessage(response)
    }

    suspend fun setReaction(messageId: String, emoji: String) {
        val response = messageApiCall(messageId) { messagesApi.addReaction(messageId, ReactionCreateDto(emoji)) }
        applyRemoteMessage(response)
    }

    suspend fun removeReaction(messageId: String) {
        messageApiCall(messageId) { messagesApi.removeReaction(messageId) }
        reactionDao.delete(messageId, partnerRepository.ensureSelfProfileExists())
    }

    /** Marks every currently-unread incoming message read — one bulk request
     * (`POST /messages/read`) rather than one round-trip per message, falling back to the
     * per-message endpoint on a server that predates the bulk one. */
    suspend fun markIncomingAsRead() {
        val selfId = partnerRepository.ensureSelfProfileExists()
        sendReceipts(messageDao.unreadIncomingIds(selfId), read = true)
    }

    /** Sweeps every locally-undelivered incoming message and acks it — covers messages that only
     * reached this device through a REST sync (e.g. sent while the console was closed) rather than
     * the live `message.new` event, which acks inline via [ackDeliveryIfIncoming]. Bulk, same
     * fallback as [markIncomingAsRead]. */
    private suspend fun markIncomingAsDelivered() {
        val selfId = partnerRepository.ensureSelfProfileExists()
        sendReceipts(messageDao.undeliveredIncomingIds(selfId), read = false)
    }

    private suspend fun sendReceipts(ids: List<String>, read: Boolean) {
        if (ids.isEmpty()) return
        for (chunk in ids.chunked(BULK_RECEIPT_CHUNK)) {
            val bulk = try {
                consoleApiCall {
                    val body = MessageIdsBulkDto(chunk)
                    if (read) messagesApi.markReadBulk(body) else messagesApi.markDeliveredBulk(body)
                }
            } catch (e: ConsoleApiException) {
                if (e.httpStatusCode !in BULK_UNSUPPORTED_STATUSES) throw e
                null
            }
            if (bulk != null) {
                applyRemoteMessagesInOrder(bulk)
                continue
            }
            // Older server without the bulk endpoints.
            val results = chunk.mapNotNull { messageId ->
                runCatching {
                    messageApiCall(messageId) {
                        if (read) messagesApi.markRead(messageId) else messagesApi.markDelivered(messageId)
                    }
                }.getOrNull()
            }
            applyRemoteMessagesInOrder(results)
        }
    }

    /** Live counterpart to [markIncomingAsDelivered] — acks a just-received `message.new` inline
     * instead of waiting for the next reconnect sweep, so the sender sees the delivered tick
     * without a round-trip delay while the partner's device is actually online. No-op for a
     * message this device sent itself, or one that's already delivered. */
    private suspend fun ackDeliveryIfIncoming(dto: MessageOutDto) {
        val selfId = partnerRepository.ensureSelfProfileExists()
        if (dto.senderId != selfId && dto.deliveredAt == null && dto.deletedAt == null) {
            runCatching { consoleApiCall { messagesApi.markDelivered(dto.id) } }
                .onSuccess { applyRemoteMessage(it) }
        }
    }

    /** `notification_service.notify_user` (server) only sends an FCM push when it *couldn't*
     * deliver the WS event live — a message delivered live (this device's WebSocket connection is
     * up, the common case whenever the console has any live connection at all, not just when it's
     * actually foregrounded) would otherwise show no notification whatsoever, since only
     * [com.wwwescape.deviceinfox.console.push.ConsoleFcmService] used to know how to show one. This
     * is the live-path counterpart, using the exact same [ConsolePushNotifier] so wording/channel/
     * unseen-count behavior is identical regardless of which path actually delivered the message.
     *
     * No-ops for a message this device sent itself (its own `message.new` echo, same check
     * [ackDeliveryIfIncoming] already makes), and for one whose conversation is already on screen
     * ([PresenceRepository.isSelfInMessagesScreen]) — matching WhatsApp/Signal's own "no
     * notification for the chat you're already looking at" behavior, and mirroring the "Here"
     * presence tier's exact same signal (just read locally here instead of relayed to the
     * partner).
     *
     * `message.new` only — deliberately *not* called for `message.updated` (edits), nor
     * `message.deleted`/`message.bulk_deleted`. An earlier version of this function covered
     * `message.updated` too, on the reasoning that the server's own `fcm_data` on an edit already
     * notified via the FCM path, so leaving this live path silent would be an inconsistency. That
     * turned out to be the wrong fix for the wrong problem: an edit or delete showing the exact
     * same "New message" wording as a genuinely new message reads as a false/"ghost" notification
     * — nothing new to find when the chat is opened. The server-side fix (edit/delete/bulk-delete
     * now all pass `fcm_data=None`, matching `mark_delivered`/`mark_read`'s existing shape) closes
     * that gap from the other side instead, so this function no longer needs to chase it — it's
     * back to covering only the one case that's actually a new message. */
    private suspend fun notifyIfIncomingAndNotOnScreen(dto: MessageOutDto) {
        val selfId = partnerRepository.ensureSelfProfileExists()
        if (dto.senderId == selfId) return
        if (presenceRepository.isSelfInMessagesScreen.first()) return
        pushNotifier.showCategoryNotification(PushCategory.MESSAGE)
    }

    /** Every case's payload shape mirrors exactly what its corresponding `notify_user(...)` call
     * sends in `message_service.py` — `message.new`/`message.updated` carry a full serialized
     * `MessageOut` under `"message"`; everything else only carries the ids involved, since the
     * server never re-serializes a whole message just to report a pin/star/reaction/read
     * change. */
    private suspend fun handleWsEvent(event: WsEvent) {
        when (event.type) {
            "message.new" -> {
                val messageJson = event.data["message"] ?: return
                val dto = json.decodeFromJsonElement<MessageOutDto>(messageJson)
                applyRemoteMessage(dto)
                ackDeliveryIfIncoming(dto)
                notifyIfIncomingAndNotOnScreen(dto)
            }
            "message.updated" -> {
                val messageJson = event.data["message"] ?: return
                val dto = json.decodeFromJsonElement<MessageOutDto>(messageJson)
                applyRemoteMessage(dto)
            }
            // Same full-MessageOut-payload shape as message.updated (see message_service.vote_poll/
            // close_poll) — a vote change can touch several options at once (multi-select) or move
            // a vote from one option to another (single-select), which doesn't reduce to a clean
            // single-field delta the way a reaction add/remove does. Deliberately no
            // notifyIfIncomingAndNotOnScreen here, unlike message.new/message.updated — that check
            // is keyed on dto.senderId, which for a poll is always its original creator, never
            // whoever just voted/closed it, so it can't actually tell "my partner just did this"
            // apart from "I just did this myself" the way it correctly can for a real edit. No
            // notification for poll activity is the safer default until that's worth solving.
            "message.poll_voted", "message.poll_closed" -> {
                val messageJson = event.data["message"] ?: return
                val dto = json.decodeFromJsonElement<MessageOutDto>(messageJson)
                applyRemoteMessage(dto)
            }
            // Always the partner's own message (the server never sends this to the deleter). The
            // scrubbed `message` payload carries the bumped updated_at for the stale-write guard;
            // the bare-id fallback covers a server that predates it.
            "message.deleted" -> {
                val messageId = event.data.messageId() ?: return
                val messageJson = event.data["message"]
                if (messageJson != null) {
                    applyRemoteMessage(json.decodeFromJsonElement<MessageOutDto>(messageJson))
                } else {
                    messageDao.softDelete(messageId)
                    dropLocalMedia(messageId)
                }
            }
            // The partner's "Undo Delete" — full content again; applyRemoteMessage re-downloads
            // any media dropped on delete. Deliberately silent (no notification), like the delete.
            "message.restored" -> {
                val messageJson = event.data["message"] ?: return
                val dto = json.decodeFromJsonElement<MessageOutDto>(messageJson)
                applyRemoteMessage(dto)
                ackDeliveryIfIncoming(dto)
            }
            "message.bulk_deleted" -> {
                clearLocalConversation()
                _conversationWipedEvent.tryEmit(Unit)
            }
            "message.pinned", "message.unpinned" -> {
                messageDao.setPinned(event.data.messageId() ?: return, event.type == "message.pinned")
            }
            "message.starred", "message.unstarred" -> {
                messageDao.setStarred(event.data.messageId() ?: return, event.type == "message.starred")
            }
            "message.reaction.added" -> {
                val messageId = event.data.messageId() ?: return
                val userId = event.data["user_id"]?.jsonPrimitive?.content ?: return
                val emoji = event.data["emoji"]?.jsonPrimitive?.content ?: return
                reactionDao.upsert(
                    ReactionEntity(messageId = messageId, partnerId = userId, emoji = emoji, reactedAtEpochMillis = System.currentTimeMillis()),
                )
            }
            "message.reaction.removed" -> {
                val messageId = event.data.messageId() ?: return
                val userId = event.data["user_id"]?.jsonPrimitive?.content ?: return
                reactionDao.delete(messageId, userId)
            }
            "message.read" -> {
                val messageId = event.data.messageId() ?: return
                val readAt = event.data["read_at"]?.jsonPrimitive?.content ?: return
                messageDao.setRead(messageId, readAt.isoDateTimeToEpochMillis())
            }
            "message.delivered" -> {
                val messageId = event.data.messageId() ?: return
                val deliveredAt = event.data["delivered_at"]?.jsonPrimitive?.content ?: return
                messageDao.setDelivered(messageId, deliveredAt.isoDateTimeToEpochMillis())
            }
            "message.link_preview_ready" -> {
                val messageId = event.data.messageId() ?: return
                val previewJson = event.data["link_preview"] ?: return
                val preview = json.decodeFromJsonElement<LinkPreviewWsDto>(previewJson)
                val imagePath = preview.mediaId?.let { mediaId ->
                    runCatching { mediaStorage.downloadToMediaDir(mediaId, isVoice = false) }.getOrNull()?.filePath
                }
                messageDao.setLinkPreview(
                    id = messageId,
                    url = preview.url,
                    title = preview.title,
                    description = preview.description,
                    imagePath = imagePath,
                )
            }
        }
    }

    private fun JsonObject.messageId(): String? = this["message_id"]?.jsonPrimitive?.content

    private suspend fun applyRemoteMessage(dto: MessageOutDto) {
        val applied = database.withTransaction { applyRemoteMessageLocal(dto) } ?: return
        launchMediaFetch(applied)
    }

    /** What [applyRemoteMessageLocal] hands to [fetchRemoteMedia] — the pre-upsert link-preview
     * image path has to be captured before the upsert overwrites it. */
    private class AppliedMessage(val dto: MessageOutDto, val existingLinkPreviewImagePath: String?)

    /** Media downloads run detached from the write path: the message row is visible (and the
     * delivery ack sent) immediately, and the image/voice note fills in once downloaded — rather
     * than every sync page and every live `message.new` waiting on downloads, one at a time. */
    private fun launchMediaFetch(applied: AppliedMessage) {
        scope.launch {
            val id = applied.dto.id
            if (!mediaFetchInFlightMutex.withLock { mediaFetchInFlight.add(id) }) return@launch
            try {
                mediaFetchSemaphore.withPermit { runCatching { fetchRemoteMedia(applied) } }
            } finally {
                mediaFetchInFlightMutex.withLock { mediaFetchInFlight.remove(id) }
            }
        }
    }

    /** The purely-local half of applying a server copy — must run inside a transaction (callers
     * wrap it). Returns null when the copy was stale and skipped. */
    private suspend fun applyRemoteMessageLocal(dto: MessageOutDto): AppliedMessage? {
        // A local SENDING/FAILED placeholder from sendText() (or, for media, one of the send*()
        // functions below) is keyed by client_message_id (the id generated before the send even
        // started), never by the server-assigned dto.id. replacePending reconciles the two as a
        // single transaction — see its own doc comment for why that matters — rather than this
        // deleting the placeholder as a separate statement before the upsert below. This also
        // covers a rarer case the same way: if a send's HTTP response was lost after the server
        // had already created the message (dropped connection mid-round-trip), the placeholder
        // would otherwise be stuck FAILED forever, showing as a permanent "Not sent" ghost bubble
        // once the real message shows up here later via a resync/WS event as a second, separate
        // row — reconciling here, keyed off the id every applyRemoteMessage caller already has, is
        // the one place that cleanup can happen for every path (send, sync, WS) at once.

        // Read before the upsert below overwrites it — an @Upsert replaces the whole row, and
        // toMessageEntity() has no way to know a link-preview image was already downloaded by a
        // previous call unless it's told, so a full resync (every reconnect) doesn't wipe it back
        // to null and force a redundant re-download every time.
        // Stale-write guard: drop a copy older than the one already applied. Without this, a sync
        // page fetched just before a delete (or an undo) could land after it and silently revert
        // it — which is exactly how a deleted message used to reappear after reopening the app.
        // Equal timestamps still apply: reactions/stars/votes don't bump updated_at.
        val incomingUpdatedAt = dto.updatedAt?.isoDateTimeToEpochMillis()
        val existingUpdatedAt = messageDao.serverUpdatedAt(dto.id)
        if (incomingUpdatedAt != null && existingUpdatedAt != null && incomingUpdatedAt < existingUpdatedAt) return null

        val existingLinkPreviewImagePath = messageDao.linkPreviewImagePath(dto.id)
        // Callers hold a transaction around this, so observers never see an in-between state — in
        // particular a poll without its options: replacePending deletes an optimistic placeholder
        // row (cascading away its placeholder poll options, see sendPoll) before
        // replacePollOptions inserts the server's real ones. Media/link-preview downloads happen
        // afterwards in fetchRemoteMedia — a transaction must never be held across network calls.
        messageDao.replacePending(dto.clientMessageId, dto.toMessageEntity(existingLinkPreviewImagePath))

        reactionDao.deleteAllForMessage(dto.id)
        dto.reactions.forEach { reaction ->
            reactionDao.upsert(
                ReactionEntity(
                    messageId = dto.id,
                    partnerId = reaction.userId,
                    emoji = reaction.emoji,
                    reactedAtEpochMillis = System.currentTimeMillis(),
                ),
            )
        }

        replacePollOptions(dto)
        return AppliedMessage(dto, existingLinkPreviewImagePath)
    }

    private suspend fun fetchRemoteMedia(applied: AppliedMessage) {
        val dto = applied.dto
        val existingLinkPreviewImagePath = applied.existingLinkPreviewImagePath
        // A partner's "Delete for both" arrives scrubbed (no mediaId) — free whatever was cached.
        // The sender's own deleted media is kept (and fetched if missing, e.g. after a reinstall)
        // since either Undo Delete needs it.
        val isOwnMessage = dto.senderId == partnerRepository.ensureSelfProfileExists()
        if (dto.deletedAt != null && !isOwnMessage) dropLocalMedia(dto.id)

        val mediaId = dto.mediaId
        if (mediaId != null && (dto.deletedAt == null || isOwnMessage)) {
            when (dto.type) {
                MessageTypeDto.IMAGE -> {
                    if (!attachmentDao.existsForMessage(dto.id)) {
                        val downloaded = runCatching { mediaStorage.downloadToMediaDir(mediaId, isVoice = false) }.getOrNull()
                        if (downloaded != null) {
                            attachmentDao.insert(
                                AttachmentEntity(
                                    id = UUID.randomUUID().toString(),
                                    messageId = dto.id,
                                    attachmentKind = "IMAGE",
                                    filePath = downloaded.filePath,
                                    mimeType = downloaded.mimeType,
                                    widthPx = downloaded.widthPx,
                                    heightPx = downloaded.heightPx,
                                    sizeBytes = File(downloaded.filePath).length(),
                                ),
                            )
                        }
                    }
                }
                MessageTypeDto.VOICE -> {
                    if (!voiceNoteDao.existsForMessage(dto.id)) {
                        val downloaded = runCatching { mediaStorage.downloadToMediaDir(mediaId, isVoice = true) }.getOrNull()
                        if (downloaded != null) {
                            voiceNoteDao.insert(
                                VoiceNoteEntity(
                                    id = UUID.randomUUID().toString(),
                                    messageId = dto.id,
                                    filePath = downloaded.filePath,
                                    durationMillis = (downloaded.durationMs ?: 0).toLong(),
                                ),
                            )
                        }
                    }
                }
                // Deliberately does NOT download the video itself here — unlike image/voice,
                // which are small enough to always fetch eagerly, a video can be up to 150MB.
                // Only its poster-frame thumbnail (a plain message_image asset) downloads now;
                // the real bytes are fetched lazily later via MessageRepository.downloadVideoIfNeeded,
                // on tap, from the video viewer.
                MessageTypeDto.VIDEO -> {
                    if (!attachmentDao.existsForMessage(dto.id)) {
                        val videoAsset = runCatching { mediaStorage.getAssetMetadata(mediaId) }.getOrNull()
                        val thumbnailId = videoAsset?.thumbnailMediaId
                        val downloadedThumbnail = thumbnailId?.let {
                            runCatching { mediaStorage.downloadToMediaDir(it, isVoice = false) }.getOrNull()
                        }
                        if (videoAsset != null && downloadedThumbnail != null) {
                            attachmentDao.insert(
                                AttachmentEntity(
                                    id = UUID.randomUUID().toString(),
                                    messageId = dto.id,
                                    attachmentKind = "VIDEO",
                                    filePath = downloadedThumbnail.filePath,
                                    mimeType = videoAsset.mimeType,
                                    widthPx = downloadedThumbnail.widthPx,
                                    heightPx = downloadedThumbnail.heightPx,
                                    sizeBytes = videoAsset.sizeBytes,
                                    mediaId = videoAsset.id,
                                    durationMs = videoAsset.durationMs,
                                    localVideoFilePath = null,
                                ),
                            )
                        }
                    }
                }
                // No preview to fetch at all — just the metadata needed to render the file-icon
                // bubble (filename/size). The actual bytes stay lazy, same reasoning as VIDEO.
                MessageTypeDto.DOCUMENT -> {
                    if (!attachmentDao.existsForMessage(dto.id)) {
                        val documentAsset = runCatching { mediaStorage.getAssetMetadata(mediaId) }.getOrNull()
                        if (documentAsset != null) {
                            attachmentDao.insert(
                                AttachmentEntity(
                                    id = UUID.randomUUID().toString(),
                                    messageId = dto.id,
                                    attachmentKind = "DOCUMENT",
                                    filePath = "",
                                    mimeType = documentAsset.mimeType,
                                    widthPx = null,
                                    heightPx = null,
                                    sizeBytes = documentAsset.sizeBytes,
                                    mediaId = documentAsset.id,
                                    originalFilename = documentAsset.originalFilename,
                                    localDocumentFilePath = null,
                                ),
                            )
                        }
                    }
                }
                else -> Unit
            }
        }

        val linkPreviewMediaId = dto.linkPreviewMediaId
        val linkPreviewUrl = dto.linkPreviewUrl
        if (linkPreviewMediaId != null && linkPreviewUrl != null && existingLinkPreviewImagePath == null) {
            val downloaded = runCatching { mediaStorage.downloadToMediaDir(linkPreviewMediaId, isVoice = false) }.getOrNull()
            if (downloaded != null) {
                messageDao.setLinkPreview(
                    id = dto.id,
                    url = linkPreviewUrl,
                    title = dto.linkPreviewTitle,
                    description = dto.linkPreviewDescription,
                    imagePath = downloaded.filePath,
                )
            }
        }
    }

    /** Shared by [applyRemoteMessage] (sync/WS) and [sendPoll] (this device's own send) — the
     * one place a [MessageOutDto]'s poll option/vote state gets written to Room, so both paths
     * apply the exact same delete-then-insert-wholesale logic rather than drifting apart. */
    private suspend fun replacePollOptions(dto: MessageOutDto) {
        pollOptionDao.deleteForMessage(dto.id)
        val options = dto.poll?.options ?: return
        pollOptionDao.insertAll(
            options.map { option ->
                PollOptionEntity(
                    id = option.id,
                    messageId = dto.id,
                    optionText = option.text,
                    orderIndex = option.orderIndex,
                    votedByPartnerIds = option.votedBy,
                )
            },
        )
    }

    private fun MessageOutDto.toMessageEntity(linkPreviewImagePath: String? = null) = MessageEntity(
        id = id,
        senderId = senderId,
        body = body,
        replyToId = replyToId,
        sentAtEpochMillis = createdAt.isoDateTimeToEpochMillis(),
        editedAtEpochMillis = editedAt?.isoDateTimeToEpochMillis(),
        isDeleted = deletedAt != null,
        isStarred = isStarredByMe,
        isPinned = isPinned,
        isRead = readAt != null,
        deliveryState = if (deliveredAt != null) MessageDeliveryState.DELIVERED else MessageDeliveryState.SENT,
        linkPreviewUrl = linkPreviewUrl,
        linkPreviewTitle = linkPreviewTitle,
        linkPreviewDescription = linkPreviewDescription,
        linkPreviewImagePath = linkPreviewImagePath,
        readAtEpochMillis = readAt?.isoDateTimeToEpochMillis(),
        deliveredAtEpochMillis = deliveredAt?.isoDateTimeToEpochMillis(),
        pollAllowsMultiple = poll?.allowsMultiple ?: false,
        pollClosedAtEpochMillis = poll?.closedAt?.isoDateTimeToEpochMillis(),
        locationLat = locationLat,
        locationLng = locationLng,
        mediaGroupId = mediaGroupId,
        serverUpdatedAtEpochMillis = updatedAt?.isoDateTimeToEpochMillis(),
        replyToMediaGroupId = replyToMediaGroupId,
    )

    private companion object {
        const val PAGE_SIZE = 100
        const val MAX_SYNC_PAGES = 5
        const val CHANGES_CURSOR_OVERLAP_MILLIS = 60_000L
        const val HTTP_NOT_FOUND = 404
        const val INITIAL_WINDOW = 150
        const val WINDOW_STEP = 100
        const val NO_LIMIT = -1
        const val MEDIA_FETCH_PARALLELISM = 3
        const val BULK_RECEIPT_CHUNK = 500
        const val VISIBLE_WAIT_TIMEOUT_MILLIS = 5_000L
    }
}

/** The `link_preview` object inside a `message.link_preview_ready` WS event — narrower than
 * [MessageOutDto], since that event only ever carries these 4 fields (see
 * `app/services/message_service.py`'s `_fetch_and_attach_link_preview`). */
@Serializable
private data class LinkPreviewWsDto(
    val url: String,
    val title: String? = null,
    val description: String? = null,
    @SerialName("media_id") val mediaId: String? = null,
)

internal fun MessageWithDetails.toConsoleMessage(
    selfPartnerId: String?,
    hiddenIds: Set<String> = emptySet(),
    softRestoredIds: Set<String> = emptySet(),
): ConsoleMessage {
    val repliedTo = repliedToMessages.firstOrNull()
    val attachment = attachments.firstOrNull()
    val voiceNote = voiceNotes.firstOrNull()
    val isHiddenForMe = message.id in hiddenIds
    val isSoftRestored = message.isDeleted && message.id in softRestoredIds && !isHiddenForMe
    return ConsoleMessage(
        id = message.id,
        senderId = message.senderId,
        isFromSelf = message.senderId == selfPartnerId,
        body = message.body,
        sentAtEpochMillis = message.sentAtEpochMillis,
        editedAtEpochMillis = message.editedAtEpochMillis,
        // "Delete for me" (hiddenIds) renders identically to a real (sender-initiated) delete —
        // see HomeScreen.kt's tombstone rendering, which only checks this one flag — even though
        // the real body/attachment/voiceNote below stay populated; the Compose layer is what
        // actually suppresses them. A soft-restored message is the one exception: deleted
        // server-side, but rendered normally (with a deleted marker) on this device.
        isDeleted = (message.isDeleted && !isSoftRestored) || isHiddenForMe,
        isDeletedForEveryone = message.isDeleted,
        isHiddenForMe = isHiddenForMe,
        isSoftRestored = isSoftRestored,
        isStarred = message.isStarred,
        isPinned = message.isPinned,
        isRead = message.isRead,
        replyPreview = repliedTo?.let {
            fun isGone(target: MessageEntity) =
                (target.isDeleted && target.id !in softRestoredIds) || target.id in hiddenIds
            // Null for an ordinary reply, and once every item is deleted — which then reads as a
            // reply to the (deleted) item in replyToId.
            val album = repliedToAlbum.filterNot { item -> isGone(item.message) }.takeIf { items -> items.isNotEmpty() }
                ?.let { items ->
                    val videos = items.count { item -> item.attachments.firstOrNull()?.attachmentKind == "VIDEO" }
                    AlbumCounts(photos = items.size - videos, videos = videos)
                }
            ReplyPreview(
                messageId = it.id,
                senderId = it.senderId,
                bodyPreview = it.body,
                isDeleted = album == null && isGone(it),
                album = album,
                kind = when {
                    repliedToPollOptions.isNotEmpty() -> ReplyPreviewKind.POLL
                    it.locationLat != null && it.locationLng != null -> ReplyPreviewKind.LOCATION
                    repliedToAttachments.firstOrNull()?.attachmentKind == "DOCUMENT" -> ReplyPreviewKind.DOCUMENT
                    repliedToAttachments.isNotEmpty() || repliedToVoiceNotes.isNotEmpty() -> ReplyPreviewKind.MEDIA
                    else -> null
                },
            )
        },
        attachment = attachment?.let {
            MessageAttachment(
                kind = when (it.attachmentKind) {
                    "VIDEO" -> MessageAttachmentKind.VIDEO
                    "DOCUMENT" -> MessageAttachmentKind.DOCUMENT
                    else -> MessageAttachmentKind.IMAGE
                },
                filePath = it.filePath,
                mimeType = it.mimeType,
                widthPx = it.widthPx,
                heightPx = it.heightPx,
                sizeBytes = it.sizeBytes,
                mediaId = it.mediaId,
                durationMillis = it.durationMs?.toLong(),
                localVideoFilePath = it.localVideoFilePath,
                originalFilename = it.originalFilename,
                localDocumentFilePath = it.localDocumentFilePath,
            )
        },
        voiceNote = voiceNote?.let { MessageVoiceNote(filePath = it.filePath, durationMillis = it.durationMillis) },
        linkPreview = message.linkPreviewUrl?.let {
            MessageLinkPreview(
                url = it,
                title = message.linkPreviewTitle,
                description = message.linkPreviewDescription,
                imagePath = message.linkPreviewImagePath,
            )
        },
        reactions = reactions.map {
            MessageReaction(partnerId = it.partnerId, emoji = it.emoji, isMine = it.partnerId == selfPartnerId)
        },
        myReaction = reactions.firstOrNull { it.partnerId == selfPartnerId }?.emoji,
        poll = pollOptions.takeIf { it.isNotEmpty() }?.let { options ->
            MessagePoll(
                allowsMultiple = message.pollAllowsMultiple,
                closedAtEpochMillis = message.pollClosedAtEpochMillis,
                options = options.sortedBy { it.orderIndex }.map { option ->
                    MessagePollOption(
                        id = option.id,
                        text = option.optionText,
                        orderIndex = option.orderIndex,
                        votedByPartnerIds = option.votedByPartnerIds,
                        votedBySelf = selfPartnerId != null && selfPartnerId in option.votedByPartnerIds,
                    )
                },
            )
        },
        location = message.locationLat?.let { lat ->
            message.locationLng?.let { lng -> MessageLocation(lat = lat, lng = lng) }
        },
        deliveryState = message.deliveryState,
        readAtEpochMillis = message.readAtEpochMillis,
        deliveredAtEpochMillis = message.deliveredAtEpochMillis,
        mediaGroupId = message.mediaGroupId,
    )
}
