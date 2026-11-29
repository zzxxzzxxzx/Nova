package com.example.browser

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.os.Environment
import android.print.PrintAttributes
import android.print.PrintManager
import android.provider.MediaStore
import android.webkit.WebView
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.roundToInt

data class PageOutlineItem(
    val level: Int,
    val text: String
)

data class ExtractedTable(
    val caption: String,
    val headers: List<String>,
    val rows: List<List<String>>
)

data class UnitConversionResult(
    val sourceExpression: String,
    val convertedExpression: String,
    val category: String
)

data class PagePerformanceMetrics(
    val domNodes: Int = 0,
    val wordCount: Int = 0,
    val estimatedHeapMb: Double = 0.0
)

data class PageIntelligenceResult(
    val outline: List<PageOutlineItem> = emptyList(),
    val tables: List<ExtractedTable> = emptyList(),
    val keywords: List<String> = emptyList(),
    val unitConversions: List<UnitConversionResult> = emptyList(),
    val metrics: PagePerformanceMetrics = PagePerformanceMetrics()
)

object PageIntelligenceExtractor {

    const val JS_EXTRACT_READER: String = """
        (function() {
            var title = document.title || '';
            var article = document.querySelector('article, main, [role="main"]') || document.body;
            if (!article) return JSON.stringify({title: title, content: ''});
            var clone = article.cloneNode(true);
            var junk = clone.querySelectorAll('script, style, nav, footer, aside, noscript, iframe, .ad, .advertisement');
            for (var i = 0; i < junk.length; i++) { junk[i].remove(); }
            var blocks = clone.querySelectorAll('h1, h2, h3, p, li, blockquote, pre');
            var parts = [];
            for (var j = 0; j < blocks.length; j++) {
                var txt = (blocks[j].innerText || '').trim();
                if (txt.length > 0) {
                    var tag = blocks[j].tagName.toLowerCase();
                    if (tag === 'h1' || tag === 'h2' || tag === 'h3') {
                        parts.push('## ' + txt);
                    } else if (tag === 'li') {
                        parts.push('• ' + txt);
                    } else {
                        parts.push(txt);
                    }
                }
            }
            var joined = parts.length > 0 ? parts.join('\n\n') : (clone.innerText || '');
            return JSON.stringify({title: title, content: joined.slice(0, 30000)});
        })();
    """

    const val JS_EXTRACT_INTELLIGENCE: String = """
        (function() {
            var headings = [];
            var hs = document.querySelectorAll('h1, h2, h3, h4');
            for (var i = 0; i < Math.min(hs.length, 40); i++) {
                var t = (hs[i].innerText || '').trim();
                if (t.length > 0) {
                    headings.push({level: parseInt(hs[i].tagName.substring(1)), text: t.slice(0, 140)});
                }
            }
            var tables = [];
            var tbls = document.querySelectorAll('table');
            for (var ti = 0; ti < Math.min(tbls.length, 6); ti++) {
                var tbl = tbls[ti];
                var cap = tbl.caption ? (tbl.caption.innerText || '').trim() : ('Table ' + (ti + 1));
                var headers = [];
                var ths = tbl.querySelectorAll('thead th, tr:first-child th');
                for (var hi = 0; hi < Math.min(ths.length, 10); hi++) {
                    headers.push((ths[hi].innerText || '').trim().slice(0, 40));
                }
                var rows = [];
                var trs = tbl.querySelectorAll('tbody tr, tr');
                for (var ri = 0; ri < Math.min(trs.length, 15); ri++) {
                    var tds = trs[ri].querySelectorAll('td');
                    if (tds.length === 0) continue;
                    var row = [];
                    for (var ci = 0; ci < Math.min(tds.length, 10); ci++) {
                        row.push((tds[ci].innerText || '').trim().slice(0, 60));
                    }
                    rows.push(row);
                }
                if (rows.length > 0 || headers.length > 0) {
                    tables.push({caption: cap, headers: headers, rows: rows});
                }
            }
            var bodyText = (document.body && document.body.innerText) ? document.body.innerText.slice(0, 12000) : '';
            var domNodes = document.getElementsByTagName('*').length;
            var heapMb = (window.performance && window.performance.memory && window.performance.memory.usedJSHeapSize)
                ? (window.performance.memory.usedJSHeapSize / (1024 * 1024))
                : (domNodes * 0.015);
            return JSON.stringify({
                headings: headings,
                tables: tables,
                sampleText: bodyText,
                domNodes: domNodes,
                heapMb: heapMb
            });
        })();
    """

    fun unescapeEvalResult(raw: String?): String {
        if (raw.isNullOrBlank() || raw == "null") return ""
        return runCatching {
            // evaluateJavascript JSON-encodes string return values
            JSONObject("{\"v\":$raw}").optString("v", "")
        }.getOrElse {
            raw.removeSurrounding("\"")
                .replace("\\n", "\n")
                .replace("\\\"", "\"")
                .replace("\\\\", "\\")
        }
    }

    fun parseReaderJson(rawEval: String?): Pair<String, String> {
        val jsonStr = unescapeEvalResult(rawEval)
        if (jsonStr.isBlank()) return "" to ""
        return runCatching {
            val obj = JSONObject(jsonStr)
            obj.optString("title", "") to obj.optString("content", "")
        }.getOrDefault("" to "")
    }

    fun parseIntelligenceJson(rawEval: String?): PageIntelligenceResult {
        val jsonStr = unescapeEvalResult(rawEval)
        if (jsonStr.isBlank()) return PageIntelligenceResult()
        return runCatching {
            val obj = JSONObject(jsonStr)
            val outlineArr = obj.optJSONArray("headings") ?: JSONArray()
            val outline = (0 until outlineArr.length()).mapNotNull { idx ->
                val item = outlineArr.optJSONObject(idx) ?: return@mapNotNull null
                val text = item.optString("text", "").trim()
                if (text.isBlank()) null
                else PageOutlineItem(level = item.optInt("level", 2), text = text)
            }

            val tablesArr = obj.optJSONArray("tables") ?: JSONArray()
            val tables = (0 until tablesArr.length()).mapNotNull { idx ->
                val tbl = tablesArr.optJSONObject(idx) ?: return@mapNotNull null
                val caption = tbl.optString("caption", "Table ${idx + 1}")
                val headersArr = tbl.optJSONArray("headers") ?: JSONArray()
                val headers = (0 until headersArr.length()).map { headersArr.optString(it, "") }
                val rowsArr = tbl.optJSONArray("rows") ?: JSONArray()
                val rows = (0 until rowsArr.length()).map { rIdx ->
                    val r = rowsArr.optJSONArray(rIdx) ?: JSONArray()
                    (0 until r.length()).map { cIdx -> r.optString(cIdx, "") }
                }
                ExtractedTable(caption = caption, headers = headers, rows = rows)
            }

            val sampleText = obj.optString("sampleText", "")
            val domNodes = obj.optInt("domNodes", 0)
            val heapMb = obj.optDouble("heapMb", 0.0)
            val words = sampleText.split(Regex("\\s+")).filter { it.isNotBlank() }
            val keywords = extractTopKeywords(words)
            val conversions = detectUnitConversions(sampleText)

            PageIntelligenceResult(
                outline = outline,
                tables = tables,
                keywords = keywords,
                unitConversions = conversions,
                metrics = PagePerformanceMetrics(
                    domNodes = domNodes,
                    wordCount = words.size,
                    estimatedHeapMb = (heapMb * 10.0).roundToInt() / 10.0
                )
            )
        }.getOrDefault(PageIntelligenceResult())
    }

    fun extractTopKeywords(words: List<String>): List<String> {
        val stopWords = setOf(
            "the", "and", "for", "that", "this", "with", "from", "your", "have", "are", "was",
            "were", "will", "about", "into", "more", "than", "when", "what", "which", "their",
            "there", "they", "them", "been", "has", "had", "not", "but", "can", "all", "one",
            "our", "out", "use", "using", "also", "some", "other", "how", "who", "you", "its"
        )
        return words
            .asSequence()
            .map { it.lowercase().replace(Regex("[^a-z0-9]"), "") }
            .filter { it.length >= 4 && it !in stopWords && !it.all { ch -> ch.isDigit() } }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(10)
            .map { it.key.replaceFirstChar { c -> c.uppercase() } }
    }

    fun detectUnitConversions(text: String): List<UnitConversionResult> {
        val results = mutableListOf<UnitConversionResult>()
        val seen = mutableSetOf<String>()

        fun addUnique(res: UnitConversionResult) {
            if (results.size < 12 && seen.add(res.sourceExpression.lowercase())) {
                results.add(res)
            }
        }

        // Temperature: C <-> F
        val tempRegex = Regex("""(-?\d+(?:\.\d+)?)\s*°\s*([CFcf])\b""")
        tempRegex.findAll(text).forEach { m ->
            val v = m.groupValues[1].toDoubleOrNull() ?: return@forEach
            val unit = m.groupValues[2].uppercase()
            if (unit == "C") {
                val f = v * 9.0 / 5.0 + 32.0
                addUnique(UnitConversionResult("${fmt(v)} °C", "${fmt(f)} °F", "Temperature"))
            } else {
                val c = (v - 32.0) * 5.0 / 9.0
                addUnique(UnitConversionResult("${fmt(v)} °F", "${fmt(c)} °C", "Temperature"))
            }
        }

        // Distance: km <-> mi, cm <-> in
        val distRegex = Regex("""(\d+(?:\.\d+)?)\s*(km|kilometers|miles|mi|cm|inches|in)\b""", RegexOption.IGNORE_CASE)
        distRegex.findAll(text).forEach { m ->
            val v = m.groupValues[1].toDoubleOrNull() ?: return@forEach
            when (m.groupValues[2].lowercase()) {
                "km", "kilometers" -> addUnique(UnitConversionResult("${fmt(v)} km", "${fmt(v * 0.621371)} mi", "Distance"))
                "mi", "miles" -> addUnique(UnitConversionResult("${fmt(v)} mi", "${fmt(v * 1.60934)} km", "Distance"))
                "cm" -> addUnique(UnitConversionResult("${fmt(v)} cm", "${fmt(v * 0.393701)} in", "Length"))
                "inches", "in" -> if (v > 0) addUnique(UnitConversionResult("${fmt(v)} in", "${fmt(v * 2.54)} cm", "Length"))
            }
        }

        // Weight: kg <-> lb
        val weightRegex = Regex("""(\d+(?:\.\d+)?)\s*(kg|kilograms|lbs|lb|pounds)\b""", RegexOption.IGNORE_CASE)
        weightRegex.findAll(text).forEach { m ->
            val v = m.groupValues[1].toDoubleOrNull() ?: return@forEach
            when (m.groupValues[2].lowercase()) {
                "kg", "kilograms" -> addUnique(UnitConversionResult("${fmt(v)} kg", "${fmt(v * 2.20462)} lb", "Weight"))
                "lb", "lbs", "pounds" -> addUnique(UnitConversionResult("${fmt(v)} lb", "${fmt(v * 0.453592)} kg", "Weight"))
            }
        }

        return results
    }

    private fun fmt(v: Double): String = String.format(Locale.US, "%.1f", v)

    fun exportWebPageToPdf(activity: Activity, webView: WebView, documentTitle: String) {
        val printManager = activity.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val safeTitle = documentTitle.ifBlank { "NOVA_Webpage" }
            .replace(Regex("[^a-zA-Z0-9._ -]"), "_")
            .take(50)
        val printAdapter = webView.createPrintDocumentAdapter(safeTitle)
        printManager.print(
            safeTitle,
            printAdapter,
            PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .build()
        )
    }

    fun saveScreenshotToGallery(context: Context, bitmap: Bitmap, pageTitle: String): Result<String> {
        return runCatching {
            val cleanName = pageTitle.ifBlank { "nova_capture" }
                .replace(Regex("[^a-zA-Z0-9_-]"), "_")
                .take(36)
            val fileName = "${cleanName}_${System.currentTimeMillis()}.png"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/NOVA")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create MediaStore screenshot entry")
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 96, out)
                } ?: error("Failed to open output stream for screenshot")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                "Pictures/NOVA/$fileName"
            } else {
                val dir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                    ?: File(context.filesDir, "screenshots")
                if (!dir.exists()) dir.mkdirs()
                val file = File(dir, fileName)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 96, out)
                }
                file.absolutePath
            }
        }
    }
}
