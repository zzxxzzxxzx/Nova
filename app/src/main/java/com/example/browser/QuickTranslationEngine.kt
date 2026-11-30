package com.example.browser

import com.squareup.moshi.JsonReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CookieJar
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okio.Buffer
import java.util.concurrent.TimeUnit

data class TranslationLanguageOption(
    val code: String,
    val label: String
)

data class QuickTranslationState(
    val sourceText: String,
    val translatedText: String = "",
    val detectedSourceLangCode: String = "auto",
    val targetLangCode: String = "en",
    val isLoading: Boolean = true,
    val wasTruncated: Boolean = false,
    val errorMessage: String? = null
)

data class QuickTranslationSelectionPayload(
    val text: String,
    val isSensitiveField: Boolean,
    val pageLang: String
)

data class ParsedQuickTranslation(
    val translatedText: String,
    val detectedSourceLangCode: String
)

object QuickTranslationEngine {

    const val MAX_INPUT_CHARS = 1800

    const val EXTERNAL_DISCLOSURE =
        "Selected text is sent over HTTPS to Google Translate when you use Quick Translate. Password and payment fields are blocked automatically."

    val TARGET_LANGUAGES: List<TranslationLanguageOption> = listOf(
        TranslationLanguageOption("en", "English"),
        TranslationLanguageOption("es", "Spanish"),
        TranslationLanguageOption("fr", "French"),
        TranslationLanguageOption("de", "German"),
        TranslationLanguageOption("ja", "Japanese"),
        TranslationLanguageOption("zh-CN", "Chinese (Simplified)"),
        TranslationLanguageOption("ko", "Korean"),
        TranslationLanguageOption("ar", "Arabic"),
        TranslationLanguageOption("hi", "Hindi"),
        TranslationLanguageOption("pt", "Portuguese"),
        TranslationLanguageOption("th", "Thai"),
        TranslationLanguageOption("vi", "Vietnamese"),
        TranslationLanguageOption("it", "Italian"),
        TranslationLanguageOption("id", "Indonesian")
    )

    private val LANGUAGE_NAMES: Map<String, String> = TARGET_LANGUAGES.associate {
        it.code.lowercase() to it.label
    } + mapOf(
        "auto" to "Auto-detected",
        "ru" to "Russian",
        "nl" to "Dutch",
        "pl" to "Polish",
        "tr" to "Turkish",
        "uk" to "Ukrainian",
        "zh" to "Chinese",
        "zh-tw" to "Chinese (Traditional)"
    )

    val JS_EXTRACT_SAFE_SELECTION = """
        (function(){
          try {
            var active = document.activeElement;
            var isSens = false;
            function checkEl(el) {
              if (!el || !el.tagName) return false;
              var tag = el.tagName.toUpperCase();
              var type = (el.type || '').toLowerCase();
              var ac = (el.getAttribute && (el.getAttribute('autocomplete') || '')).toLowerCase();
              var nameId = ((el.name || '') + ' ' + (el.id || '')).toLowerCase();
              if (type === 'password') return true;
              if (ac.indexOf('cc-') !== -1 || ac.indexOf('password') !== -1 || ac.indexOf('one-time-code') !== -1) return true;
              if (/(password|passwd|passcode|cvv|cvc|cardnumber|card-number|creditcard|ssn|pin|otp|secret)/.test(nameId)) return true;
              if ((tag === 'INPUT' || tag === 'TEXTAREA') && type === 'hidden') return true;
              return false;
            }
            if (checkEl(active)) isSens = true;
            var sel = window.getSelection ? window.getSelection() : null;
            var text = '';
            if (sel && sel.rangeCount > 0) {
              text = sel.toString() || '';
              var anchor = sel.anchorNode ? (sel.anchorNode.nodeType === 1 ? sel.anchorNode : sel.anchorNode.parentElement) : null;
              if (!isSens && anchor && anchor.closest) {
                var nearestInput = anchor.closest('input, textarea');
                if (checkEl(nearestInput)) isSens = true;
              }
            }
            if (!text && active && typeof active.value === 'string' && typeof active.selectionStart === 'number' && typeof active.selectionEnd === 'number') {
              if (!isSens) {
                text = active.value.slice(active.selectionStart, active.selectionEnd);
              }
            }
            var pageLang = (document.documentElement && document.documentElement.lang) ? document.documentElement.lang : '';
            return JSON.stringify({
              sensitive: !!isSens,
              text: isSens ? '' : (text || '').trim().slice(0, ${MAX_INPUT_CHARS + 64}),
              lang: (pageLang || '').trim().slice(0, 16)
            });
          } catch (e) {
            return JSON.stringify({sensitive: false, text: '', lang: ''});
          }
        })();
    """.trimIndent()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .cookieJar(CookieJar.NO_COOKIES)
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .callTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    fun isSensitiveFieldMetadata(
        inputType: String?,
        autocomplete: String?,
        nameOrId: String?
    ): Boolean {
        val type = inputType?.lowercase()?.trim().orEmpty()
        if (type == "password") return true
        val ac = autocomplete?.lowercase()?.trim().orEmpty()
        if (ac.contains("cc-") || ac.contains("password") || ac.contains("one-time-code")) return true
        val nid = nameOrId?.lowercase()?.trim().orEmpty()
        val sensitiveRegex = Regex("(password|passwd|passcode|cvv|cvc|cardnumber|card-number|creditcard|ssn|pin|otp|secret)")
        return sensitiveRegex.containsMatchIn(nid)
    }

    fun parseSelectionPayload(rawEvalResult: String?): QuickTranslationSelectionPayload {
        val unescaped = PageIntelligenceExtractor.unescapeEvalResult(rawEvalResult)
        if (unescaped.isBlank()) {
            return QuickTranslationSelectionPayload("", isSensitiveField = false, pageLang = "")
        }
        return runCatching {
            var text = ""
            var isSensitive = false
            var lang = ""
            JsonReader.of(Buffer().writeUtf8(unescaped)).use { reader ->
                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "text" -> text = if (reader.peek() == JsonReader.Token.STRING) reader.nextString().trim() else {
                            reader.skipValue(); ""
                        }
                        "sensitive" -> isSensitive = if (reader.peek() == JsonReader.Token.BOOLEAN) reader.nextBoolean() else {
                            reader.skipValue(); false
                        }
                        "lang" -> lang = if (reader.peek() == JsonReader.Token.STRING) reader.nextString().trim() else {
                            reader.skipValue(); ""
                        }
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()
            }
            QuickTranslationSelectionPayload(
                text = text,
                isSensitiveField = isSensitive,
                pageLang = lang
            )
        }.getOrElse {
            QuickTranslationSelectionPayload(
                text = unescaped.trim(),
                isSensitiveField = false,
                pageLang = ""
            )
        }
    }

    fun languageDisplayName(code: String?): String {
        val clean = code?.trim()?.lowercase().orEmpty()
        if (clean.isBlank() || clean == "auto") return "Auto-detected"
        return LANGUAGE_NAMES[clean]
            ?: LANGUAGE_NAMES[clean.substringBefore('-')]
            ?: code!!.uppercase()
    }

    fun prepareInputText(rawText: String): Pair<String, Boolean> {
        val trimmed = rawText.trim()
        return if (trimmed.length > MAX_INPUT_CHARS) {
            trimmed.take(MAX_INPUT_CHARS) to true
        } else {
            trimmed to false
        }
    }

    suspend fun translate(
        rawText: String,
        targetLangCode: String
    ): Result<ParsedQuickTranslation> = withContext(Dispatchers.IO) {
        val (prepared, _) = prepareInputText(rawText)
        if (prepared.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Select some text to translate."))
        }

        val cleanTarget = targetLangCode.trim().ifBlank { "en" }
        val url = "https://translate.googleapis.com/translate_a/single".toHttpUrl()
            .newBuilder()
            .addQueryParameter("client", "gtx")
            .addQueryParameter("sl", "auto")
            .addQueryParameter("tl", cleanTarget)
            .addQueryParameter("dt", "t")
            .addQueryParameter("q", prepared)
            .build()

        runCatching {
            val req = Request.Builder()
                .url(url)
                .get()
                .header("Accept", "application/json")
                .build()

            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Translation service returned HTTP ${resp.code}.")
                }
                val body = resp.body?.string().orEmpty()
                parseTranslateApiResponse(body)
            }
        }
    }

    fun parseTranslateApiResponse(rawJson: String): ParsedQuickTranslation {
        val builder = StringBuilder()
        var detectedLang = "auto"
        var hasSentencesArray = false

        JsonReader.of(Buffer().writeUtf8(rawJson)).use { reader ->
            reader.beginArray()
            var index = 0
            while (reader.hasNext()) {
                when (index) {
                    0 -> {
                        if (reader.peek() == JsonReader.Token.BEGIN_ARRAY) {
                            hasSentencesArray = true
                            reader.beginArray()
                            while (reader.hasNext()) {
                                if (reader.peek() == JsonReader.Token.BEGIN_ARRAY) {
                                    reader.beginArray()
                                    if (reader.hasNext()) {
                                        if (reader.peek() == JsonReader.Token.STRING) {
                                            val piece = reader.nextString()
                                            if (piece.isNotEmpty()) builder.append(piece)
                                        } else {
                                            reader.skipValue()
                                        }
                                    }
                                    while (reader.hasNext()) {
                                        reader.skipValue()
                                    }
                                    reader.endArray()
                                } else {
                                    reader.skipValue()
                                }
                            }
                            reader.endArray()
                        } else {
                            reader.skipValue()
                        }
                    }
                    2 -> {
                        detectedLang = if (reader.peek() == JsonReader.Token.STRING) {
                            reader.nextString().ifBlank { "auto" }
                        } else {
                            reader.skipValue()
                            "auto"
                        }
                    }
                    else -> reader.skipValue()
                }
                index++
            }
            reader.endArray()
        }

        if (!hasSentencesArray) {
            throw IllegalStateException("Unexpected translation response format.")
        }
        val translated = builder.toString().trim()
        if (translated.isBlank()) {
            throw IllegalStateException("No translation text was returned.")
        }
        return ParsedQuickTranslation(
            translatedText = translated,
            detectedSourceLangCode = detectedLang
        )
    }
}
