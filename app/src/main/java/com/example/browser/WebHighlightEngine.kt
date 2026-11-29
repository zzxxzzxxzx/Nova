package com.example.browser

import com.example.data.db.HighlightColor
import com.example.data.db.WebNoteEntity
import org.json.JSONObject

data class PendingHighlightSelection(
    val tabId: String,
    val pageUrl: String,
    val pageTitle: String,
    val selectedText: String,
    val contextSnippet: String
)

data class HighlightAnchorPayload(
    val id: Long,
    val text: String,
    val contextSnippet: String,
    val cssBg: String
)

data class ValidatedHighlightInput(
    val normalizedUrl: String,
    val selectedText: String,
    val contextSnippet: String
)

object WebHighlightEngine {

    const val MAX_HIGHLIGHT_TEXT_LENGTH = 2000
    const val MAX_CONTEXT_SNIPPET_LENGTH = 360

    fun normalizeUrlForHighlight(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (!BrowserUrlUtils.isAllowedWebUrl(trimmed)) return ""
        val withoutHash = trimmed.substringBefore("#")
        return if (withoutHash.endsWith("/") && withoutHash.count { it == '/' } > 3) {
            withoutHash.trimEnd('/')
        } else {
            withoutHash
        }
    }

    fun validateHighlightPayload(
        rawUrl: String,
        rawSelectedText: String,
        rawContextSnippet: String = ""
    ): ValidatedHighlightInput? {
        val normalizedUrl = normalizeUrlForHighlight(rawUrl)
        if (normalizedUrl.isBlank()) return null

        val cleanText = sanitizeControlChars(rawSelectedText)
            .trim()
            .take(MAX_HIGHLIGHT_TEXT_LENGTH)
        if (cleanText.isBlank()) return null

        val cleanContext = sanitizeControlChars(rawContextSnippet)
            .trim()
            .take(MAX_CONTEXT_SNIPPET_LENGTH)

        return ValidatedHighlightInput(
            normalizedUrl = normalizedUrl,
            selectedText = cleanText,
            contextSnippet = cleanContext
        )
    }

    fun resolveHighlightColor(name: String): HighlightColor =
        runCatching { HighlightColor.valueOf(name.uppercase()) }.getOrDefault(HighlightColor.AMBER)

    fun toAnchorPayloads(notes: List<WebNoteEntity>): List<HighlightAnchorPayload> =
        notes.filter { it.isHighlight && it.content.isNotBlank() }.map { note ->
            HighlightAnchorPayload(
                id = note.id,
                text = note.content.take(MAX_HIGHLIGHT_TEXT_LENGTH),
                contextSnippet = note.contextSnippet.take(MAX_CONTEXT_SNIPPET_LENGTH),
                cssBg = resolveHighlightColor(note.highlightColor).cssRgba
            )
        }

    fun parseSelectionWithContextJson(rawEval: String?, fallbackText: String = ""): Pair<String, String> {
        val jsonStr = PageIntelligenceExtractor.unescapeEvalResult(rawEval)
        if (jsonStr.isBlank()) return fallbackText.trim() to ""
        return runCatching {
            val obj = JSONObject(jsonStr)
            val text = sanitizeControlChars(obj.optString("text", fallbackText)).trim()
            val before = sanitizeControlChars(obj.optString("before", "")).trim()
            val after = sanitizeControlChars(obj.optString("after", "")).trim()
            val snippet = buildString {
                if (before.isNotBlank()) append("...$before ")
                append(text.take(120))
                if (after.isNotBlank()) append(" $after...")
            }.trim().take(MAX_CONTEXT_SNIPPET_LENGTH)
            text to snippet
        }.getOrDefault(fallbackText.trim() to "")
    }

    fun buildHighlightInjectionJs(
        highlights: List<HighlightAnchorPayload>,
        scrollToId: Long? = null
    ): String {
        val jsonLiteral = buildString {
            append('[')
            highlights.forEachIndexed { index, hl ->
                if (index > 0) append(',')
                // Explicitly pass ONLY anchor id, text, contextSnippet, and background CSS — NEVER private annotations or tags
                append("{\"id\":")
                append(hl.id)
                append(",\"text\":")
                append(quoteJsonString(hl.text))
                append(",\"ctx\":")
                append(quoteJsonString(hl.contextSnippet))
                append(",\"bg\":")
                append(quoteJsonString(hl.cssBg))
                append('}')
            }
            append(']')
        }
        val scrollArg = scrollToId?.toString() ?: "null"

        return """
            (function() {
                try {
                    if (!document.body) return JSON.stringify({applied:0, missing:0});
                    var items = $jsonLiteral;
                    var scrollId = $scrollArg;
                    var applied = 0;
                    var missing = 0;

                    function clearExistingPulse() {
                        var prev = document.querySelectorAll('mark[data-nova-hl]');
                        for (var i = 0; i < prev.length; i++) {
                            prev[i].style.outline = '';
                        }
                    }

                    function findAlreadyRendered(id) {
                        return document.querySelector('mark[data-nova-hl="' + id + '"]');
                    }

                    function collectTextNodes(root) {
                        var nodes = [];
                        var walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT, {
                            acceptNode: function(node) {
                                var p = node.parentElement;
                                if (!p) return NodeFilter.FILTER_REJECT;
                                var tag = (p.tagName || '').toUpperCase();
                                if (tag === 'SCRIPT' || tag === 'STYLE' || tag === 'NOSCRIPT' || tag === 'TEXTAREA' || tag === 'INPUT' || tag === 'SELECT') {
                                    return NodeFilter.FILTER_REJECT;
                                }
                                if (p.closest && p.closest('mark[data-nova-hl]')) {
                                    return NodeFilter.FILTER_REJECT;
                                }
                                if (!node.nodeValue || node.nodeValue.trim().length === 0) {
                                    return NodeFilter.FILTER_REJECT;
                                }
                                return NodeFilter.FILTER_ACCEPT;
                            }
                        });
                        var cur;
                        while ((cur = walker.nextNode())) {
                            nodes.push(cur);
                        }
                        return nodes;
                    }

                    function wrapSingleMatch(item) {
                        var needle = (item.text || '').trim();
                        if (!needle) return false;
                        var textNodes = collectTextNodes(document.body);
                        // Pass 1: single text node match
                        for (var i = 0; i < textNodes.length; i++) {
                            var node = textNodes[i];
                            var idx = node.nodeValue.indexOf(needle);
                            if (idx >= 0) {
                                try {
                                    var range = document.createRange();
                                    range.setStart(node, idx);
                                    range.setEnd(node, idx + needle.length);
                                    var mark = document.createElement('mark');
                                    mark.setAttribute('data-nova-hl', String(item.id));
                                    mark.style.backgroundColor = item.bg;
                                    mark.style.color = 'inherit';
                                    mark.style.borderRadius = '3px';
                                    mark.style.padding = '0 2px';
                                    range.surroundContents(mark);
                                    return true;
                                } catch(_) {}
                            }
                        }
                        // Pass 2: normalized multi-node search
                        var normNeedle = needle.replace(/\s+/g, ' ');
                        var joined = '';
                        var spans = [];
                        for (var k = 0; k < textNodes.length; k++) {
                            var val = textNodes[k].nodeValue;
                            var startPos = joined.length;
                            joined += val;
                            spans.push({ node: textNodes[k], start: startPos, end: joined.length });
                        }
                        var matchIdx = joined.indexOf(needle);
                        if (matchIdx < 0) {
                            // Try collapsed whitespace search on joined string
                            var escaped = normNeedle.replace(/[.*+?^${'$'}{}()|[\]\\]/g, '\\$&').replace(/ /g, '\\s+');
                            var re = new RegExp(escaped);
                            var m = re.exec(joined);
                            if (!m) return false;
                            matchIdx = m.index;
                            var matchEnd = matchIdx + m[0].length;
                        } else {
                            var matchEnd = matchIdx + needle.length;
                        }
                        var wrappedAny = false;
                        for (var s = 0; s < spans.length; s++) {
                            var sp = spans[s];
                            if (sp.end <= matchIdx || sp.start >= matchEnd) continue;
                            var localStart = Math.max(0, matchIdx - sp.start);
                            var localEnd = Math.min(sp.node.nodeValue.length, matchEnd - sp.start);
                            if (localEnd <= localStart) continue;
                            try {
                                var r = document.createRange();
                                r.setStart(sp.node, localStart);
                                r.setEnd(sp.node, localEnd);
                                var mk = document.createElement('mark');
                                mk.setAttribute('data-nova-hl', String(item.id));
                                mk.style.backgroundColor = item.bg;
                                mk.style.color = 'inherit';
                                mk.style.borderRadius = '3px';
                                mk.style.padding = '0 2px';
                                r.surroundContents(mk);
                                wrappedAny = true;
                            } catch(_) {}
                        }
                        return wrappedAny;
                    }

                    clearExistingPulse();
                    for (var i = 0; i < items.length; i++) {
                        var item = items[i];
                        var existing = findAlreadyRendered(item.id);
                        if (existing) {
                            existing.style.backgroundColor = item.bg;
                            applied++;
                        } else if (wrapSingleMatch(item)) {
                            applied++;
                        } else {
                            missing++;
                        }
                    }

                    if (scrollId !== null) {
                        var targetEl = findAlreadyRendered(scrollId);
                        if (targetEl) {
                            targetEl.scrollIntoView({ behavior: 'smooth', block: 'center' });
                            targetEl.style.outline = '2px solid #38BDF8';
                            setTimeout(function() {
                                try { targetEl.style.outline = ''; } catch(_) {}
                            }, 2400);
                        }
                    }
                    return JSON.stringify({applied: applied, missing: missing});
                } catch(e) {
                    return JSON.stringify({applied: 0, missing: 0});
                }
            })();
        """.trimIndent()
    }

    fun parseHighlightApplyReport(rawEval: String?): Pair<Int, Int> {
        val jsonStr = PageIntelligenceExtractor.unescapeEvalResult(rawEval)
        if (jsonStr.isBlank()) return 0 to 0
        return runCatching {
            val obj = JSONObject(jsonStr)
            obj.optInt("applied", 0) to obj.optInt("missing", 0)
        }.getOrDefault(0 to 0)
    }

    private fun quoteJsonString(value: String): String {
        val sb = StringBuilder(value.length + 8)
        sb.append('"')
        for (ch in value) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '<' -> sb.append("\\u003C")
                '>' -> sb.append("\\u003E")
                '/' -> sb.append("\\/")
                '\u2028' -> sb.append("\\u2028")
                '\u2029' -> sb.append("\\u2029")
                else -> {
                    if (ch.code < 0x20) {
                        sb.append("\\u").append(ch.code.toString(16).padStart(4, '0'))
                    } else {
                        sb.append(ch)
                    }
                }
            }
        }
        sb.append('"')
        return sb.toString()
    }

    private fun sanitizeControlChars(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when {
                ch == '\n' || ch == '\r' || ch == '\t' -> sb.append(' ')
                ch.code >= 0x20 -> sb.append(ch)
            }
        }
        return sb.toString().replace(Regex("\\s+"), " ")
    }

    const val JS_EXTRACT_SELECTION_WITH_CONTEXT: String = """
        (function() {
            try {
                var sel = window.getSelection ? window.getSelection() : null;
                if (!sel || sel.rangeCount === 0) return JSON.stringify({text:'', before:'', after:''});
                var text = (sel.toString() || '').trim();
                if (!text) return JSON.stringify({text:'', before:'', after:''});
                var range = sel.getRangeAt(0);
                var container = range.commonAncestorContainer;
                var full = (container && container.textContent) ? container.textContent : '';
                var idx = full.indexOf(text);
                var before = '';
                var after = '';
                if (idx >= 0) {
                    before = full.slice(Math.max(0, idx - 60), idx).replace(/\s+/g, ' ').trim();
                    after = full.slice(idx + text.length, idx + text.length + 60).replace(/\s+/g, ' ').trim();
                }
                return JSON.stringify({text: text.slice(0, 2000), before: before, after: after});
            } catch(_) {
                return JSON.stringify({text:'', before:'', after:''});
            }
        })();
    """
}
