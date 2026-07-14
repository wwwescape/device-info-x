package com.wwwescape.deviceinfox.console.ui.home

import com.wwwescape.deviceinfox.console.data.messaging.AlbumCounts
import com.wwwescape.deviceinfox.console.data.messaging.ConsoleMessage
import com.wwwescape.deviceinfox.console.data.messaging.ReplyRef
import com.wwwescape.deviceinfox.console.data.presence.PartnerPresence

/** What the composer is replying to: [message] itself, or its whole album when [album] is set. */
data class ReplyTarget(val message: ConsoleMessage, val album: AlbumCounts? = null) {
    val ref: ReplyRef get() = ReplyRef(message.id, message.mediaGroupId.takeIf { album != null })
}

data class HomeUiState(
    val messages: List<ConsoleMessage> = emptyList(),
    val partnerDisplayName: String? = null,
    val partnerPresence: PartnerPresence? = null,
    val replyTarget: ReplyTarget? = null,
    val editingMessage: ConsoleMessage? = null,
    val isSearching: Boolean = false,
    val searchQuery: String = "",
    val selectedMessageIds: Set<String> = emptySet(),
    /** Newest pinned message — from its own query, since it can be older than the loaded window. */
    val pinnedMessage: ConsoleMessage? = null,
    /** False only until the first Room emission — keeps the empty-state text from flashing. */
    val isLoaded: Boolean = false,
) {

    /** Every non-deleted message whose body contains [searchQuery] (case-insensitive), oldest
     * first — same chronological order as [messages] itself. Unlike the filtered-list approach
     * this replaced, [messages] is never swapped out while searching: the full conversation stays
     * rendered for context, and `HomeScreen` scrolls/jumps to each id in this list in turn
     * (WhatsApp-style) rather than hiding everything that isn't a match. Empty whenever not
     * searching or the query is blank. */
    val searchMatchIds: List<String> get() =
        if (isSearching && searchQuery.isNotBlank()) {
            messages.filter { !it.isDeleted && it.body?.contains(searchQuery, ignoreCase = true) == true }.map { it.id }
        } else {
            emptyList()
        }

    /** Derived, not stored — the moment [selectedMessageIds] empties out (last item deselected),
     * this flips false on its own. */
    val isSelectionMode: Boolean get() = selectedMessageIds.isNotEmpty()

    val selectedMessages: List<ConsoleMessage> get() = messages.filter { it.id in selectedMessageIds }
    val allSelectedAreStarred: Boolean get() = selectedMessages.isNotEmpty() && selectedMessages.all { it.isStarred }
    val allSelectedArePinned: Boolean get() = selectedMessages.isNotEmpty() && selectedMessages.all { it.isPinned }

    /** WhatsApp-style: "Delete for both" joins the bulk delete only when every selected message
     * is this user's own, already-confirmed one. */
    val canBulkDeleteForEveryone: Boolean
        get() = selectedMessages.isNotEmpty() && selectedMessages.all { it.isFromSelf && it.isConfirmed }
}
