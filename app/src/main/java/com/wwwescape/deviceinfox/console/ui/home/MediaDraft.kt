package com.wwwescape.deviceinfox.console.ui.home

import android.net.Uri
import com.wwwescape.deviceinfox.console.data.messaging.MessageAttachmentKind
import java.util.UUID

data class MediaDraftItem(
    val uri: Uri,
    val kind: MessageAttachmentKind,
    val text: String = "",
    /** Several picks of the same file are allowed, so [uri] can't be the key. */
    val id: String = UUID.randomUUID().toString(),
)

/** What the send preview ([MediaSendPreviewDialog]) is holding: the picked items and their message
 * text. Never empty.
 *
 * With several items it starts as one message for all of them, which is simply the first item's
 * text (so it shows under the album); [isPerItemText] switches to one message per item. */
data class MediaDraft(val items: List<MediaDraftItem>, val isPerItemText: Boolean = false) {

    /** Every item's text joined up — what goes back into the composer on cancel, or becomes the
     * single message when switching back from per-item ones. Nothing typed is ever dropped. */
    val combinedText: String
        get() = items.map { it.text.trim() }.filter { it.isNotEmpty() }.joinToString("\n")

    fun textFor(itemId: String): String =
        (if (isPerItemText) items.firstOrNull { it.id == itemId } else items.first())?.text.orEmpty()

    fun withText(itemId: String, text: String): MediaDraft {
        val targetId = if (isPerItemText) itemId else items.first().id
        return copy(items = items.map { if (it.id == targetId) it.copy(text = text) else it })
    }

    fun plus(added: List<MediaDraftItem>, limit: Int): MediaDraft = copy(items = (items + added).take(limit))

    /** Null once the last item is removed. The shared message moves on to the new first item. */
    fun minus(itemId: String): MediaDraft? {
        val remaining = items.filter { it.id != itemId }
        if (remaining.isEmpty()) return null
        if (isPerItemText) return MediaDraft(remaining, isPerItemText = remaining.size > 1)
        return withSharedText(remaining, items.first().text)
    }

    fun togglePerItemText(): MediaDraft =
        if (isPerItemText) withSharedText(items, combinedText) else copy(isPerItemText = true)

    private fun withSharedText(items: List<MediaDraftItem>, text: String) = MediaDraft(
        items = items.mapIndexed { index, item -> item.copy(text = if (index == 0) text else "") },
        isPerItemText = false,
    )
}
