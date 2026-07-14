package com.wwwescape.deviceinfox.console.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink

private val MESSAGE_URL_REGEX = Regex("""https?://\S+""")

/** Turns every `http(s)://` substring in [body] into a tappable [LinkAnnotation.Url] span — a
 * bare, unstyled `Text(body)` before this, no link in message text was tappable at all. A null
 * `linkInteractionListener` (the default) opens the link via the ambient `LocalUriHandler`, so no
 * click handling needs wiring up here. This regex is deliberately simpler than the server's own
 * URL-matching in `link_preview_service.py` — this one only decides where to draw a tap target,
 * it never fetches anything, so it doesn't need that one's SSRF-safety concerns.
 *
 * [highlightQuery], when non-blank, additionally paints [highlightColor] behind every
 * case-insensitive occurrence of it in [body] — the WhatsApp-style in-chat search term highlight,
 * layered on top of the link spans above rather than replacing them (a URL that happens to
 * contain the search text stays tappable *and* highlighted). Built as a second pass over the
 * already-linked [AnnotatedString] (`addStyle` on indices found via plain [String.indexOf]) rather
 * than folding into the single pass above, since the two concerns (link ranges, highlight ranges)
 * can overlap arbitrarily and don't need to agree on where the other one's boundaries fall. */
internal fun annotateLinks(
    body: String,
    highlightQuery: String? = null,
    highlightColor: Color = Color.Unspecified,
): AnnotatedString {
    val linked = buildAnnotatedString {
        var lastIndex = 0
        for (match in MESSAGE_URL_REGEX.findAll(body)) {
            append(body, lastIndex, match.range.first)
            val url = match.value
            withLink(
                LinkAnnotation.Url(
                    url,
                    styles = TextLinkStyles(style = SpanStyle(textDecoration = TextDecoration.Underline)),
                ),
            ) {
                append(url)
            }
            lastIndex = match.range.last + 1
        }
        append(body, lastIndex, body.length)
    }
    if (highlightQuery.isNullOrBlank()) return linked
    return buildAnnotatedString {
        append(linked)
        var searchStart = 0
        while (true) {
            val matchIndex = linked.text.indexOf(highlightQuery, searchStart, ignoreCase = true)
            if (matchIndex < 0) break
            addStyle(SpanStyle(background = highlightColor), matchIndex, matchIndex + highlightQuery.length)
            searchStart = matchIndex + highlightQuery.length
        }
    }
}
