package com.example.voice

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import java.util.UUID

sealed interface VoiceAction {
    data class NewTab(val isIncognito: Boolean = false) : VoiceAction
    data object CloseCurrentTab : VoiceAction
    data object GoBack : VoiceAction
    data object GoForward : VoiceAction
    data object Reload : VoiceAction
    data object GoHome : VoiceAction
    data object OpenBookmarks : VoiceAction
    data object OpenHistory : VoiceAction
    data object OpenDownloads : VoiceAction
    data object OpenSettings : VoiceAction
    data object OpenTabs : VoiceAction
    data object ReadPageAloud : VoiceAction
    data object StopReading : VoiceAction
    data class NavigateOrSearch(val query: String) : VoiceAction
}

object VoiceCommandProcessor {

    fun parseVoiceCommand(rawText: String): VoiceAction {
        val text = rawText.trim()
        val lower = text.lowercase()

        return when {
            lower == "new tab" || lower == "open new tab" -> VoiceAction.NewTab(isIncognito = false)
            lower == "new private tab" || lower == "new incognito tab" || lower == "open incognito" ->
                VoiceAction.NewTab(isIncognito = true)
            lower == "close tab" || lower == "close this tab" -> VoiceAction.CloseCurrentTab
            lower == "go back" || lower == "back" || lower == "navigate back" -> VoiceAction.GoBack
            lower == "go forward" || lower == "forward" || lower == "navigate forward" -> VoiceAction.GoForward
            lower == "reload" || lower == "refresh" || lower == "reload page" -> VoiceAction.Reload
            lower == "go home" || lower == "home" || lower == "open home" -> VoiceAction.GoHome
            lower == "open bookmarks" || lower == "show bookmarks" -> VoiceAction.OpenBookmarks
            lower == "open history" || lower == "show history" -> VoiceAction.OpenHistory
            lower == "open downloads" || lower == "show downloads" -> VoiceAction.OpenDownloads
            lower == "open settings" || lower == "settings" -> VoiceAction.OpenSettings
            lower == "show tabs" || lower == "open tabs" || lower == "all tabs" -> VoiceAction.OpenTabs
            lower == "read page" || lower == "read aloud" || lower == "read this page" || lower == "speak page" ->
                VoiceAction.ReadPageAloud
            lower == "stop reading" || lower == "stop speaking" -> VoiceAction.StopReading
            lower.startsWith("open ") && lower.contains(".") -> {
                VoiceAction.NavigateOrSearch(text.removePrefix("open ").removePrefix("Open ").trim())
            }
            lower.startsWith("go to ") -> {
                VoiceAction.NavigateOrSearch(text.substring(6).trim())
            }
            else -> VoiceAction.NavigateOrSearch(text)
        }
    }
}

class NovaTtsController(
    context: Context,
    private val onSpeakingStateChanged: (Boolean) -> Unit
) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var isInitialized = false
    private var pendingText: String? = null

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isInitialized = true
            tts?.language = Locale.getDefault()
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    onSpeakingStateChanged(true)
                }

                override fun onDone(utteranceId: String?) {
                    if (utteranceId?.endsWith("_last") == true) {
                        onSpeakingStateChanged(false)
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    onSpeakingStateChanged(false)
                }
            })
            pendingText?.let {
                pendingText = null
                speak(it)
            }
        }
    }

    fun speak(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        if (!isInitialized) {
            pendingText = clean
            return
        }
        val engine = tts ?: return
        engine.stop()
        val maxLen = 3200
        val chunks = clean.chunked(maxLen)
        chunks.forEachIndexed { idx, chunk ->
            val queueMode = if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val suffix = if (idx == chunks.lastIndex) "_last" else "_$idx"
            val id = "nova_${UUID.randomUUID()}$suffix"
            val params = Bundle()
            engine.speak(chunk, queueMode, params, id)
        }
        onSpeakingStateChanged(true)
    }

    fun stop() {
        tts?.stop()
        onSpeakingStateChanged(false)
    }

    fun shutdown() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        isInitialized = false
        onSpeakingStateChanged(false)
    }
}
