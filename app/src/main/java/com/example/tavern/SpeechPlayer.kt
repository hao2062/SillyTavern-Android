package com.example.tavern

import android.app.Activity
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

class SpeechPlayer(
    activity: Activity,
    private val onPlaybackChanged: (Boolean) -> Unit,
    private val onError: (Int) -> Unit,
) {
    private var initResult: Int? = null
    private var lastUtterance: String? = null
    private var sequence = 0
    val isPlaying: Boolean get() = lastUtterance != null

    private val engine = TextToSpeech(activity) { status ->
        initResult = status
    }.apply {
        setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String) = Unit

            override fun onDone(utteranceId: String) {
                activity.runOnUiThread {
                    if (utteranceId == lastUtterance) finishPlayback()
                }
            }

            @Deprecated("Required by UtteranceProgressListener")
            override fun onError(utteranceId: String) {
                activity.runOnUiThread {
                    if (utteranceId.startsWith("$sequence:") && isPlaying) failPlayback()
                }
            }
        })
    }

    fun speak(text: String) {
        if (initResult != TextToSpeech.SUCCESS) {
            onError(if (initResult == null) R.string.voice_starting else R.string.voice_unavailable)
            return
        }

        val hasHan = text.any { Character.UnicodeScript.of(it.code) == Character.UnicodeScript.HAN }
        val language = if (hasHan) Locale.SIMPLIFIED_CHINESE else Locale.getDefault()
        if (engine.setLanguage(language) < TextToSpeech.LANG_AVAILABLE) {
            onError(R.string.voice_unavailable)
            return
        }

        val chunks = splitText(text)
        if (chunks.isEmpty()) return
        sequence++
        lastUtterance = "$sequence:${chunks.lastIndex}"
        onPlaybackChanged(true)
        for ((index, chunk) in chunks.withIndex()) {
            val queue = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            if (engine.speak(chunk, queue, null, "$sequence:$index") == TextToSpeech.ERROR) {
                failPlayback()
                return
            }
        }
    }

    fun stop() {
        if (!isPlaying) return
        finishPlayback()
        engine.stop()
    }

    fun close() {
        stop()
        engine.shutdown()
    }

    private fun failPlayback() {
        stop()
        onError(R.string.voice_unavailable)
    }

    private fun finishPlayback() {
        lastUtterance = null
        onPlaybackChanged(false)
    }

    private fun splitText(text: String): List<String> = buildList {
        val limit = TextToSpeech.getMaxSpeechInputLength().coerceAtMost(1000)
        var start = 0
        while (start < text.length) {
            var end = minOf(start + limit, text.length)
            if (end < text.length) {
                val boundary = text.lastIndexOfAny("。！？.!?\n ".toCharArray(), end - 1)
                if (boundary > start + limit / 2) end = boundary + 1
                if (text[end - 1].isHighSurrogate() && text[end].isLowSurrogate()) end--
            }
            val chunk = text.substring(start, end).trim()
            if (chunk.isNotEmpty()) add(chunk)
            start = end
        }
    }
}
