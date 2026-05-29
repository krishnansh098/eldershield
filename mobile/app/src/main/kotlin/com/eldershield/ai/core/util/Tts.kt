package com.eldershield.ai.core.util

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import timber.log.Timber
import java.util.Locale

/**
 * Lightweight wrapper around Android's TextToSpeech engine.
 *
 * `rememberTtsController()` initializes a TextToSpeech instance scoped to the
 * current composition. The engine is initialized off the main thread by the
 * platform; calls before `isReady` is true are buffered and no-op'd.
 *
 * Why not use a system-wide singleton: TTS engines hold platform resources and
 * speech audio focus. Tying it to a screen's lifecycle (via DisposableEffect)
 * means leaving the screen reliably stops speech.
 */
class TtsController internal constructor(private val context: Context) {
    private var tts: TextToSpeech? = null
    val isReady: MutableState<Boolean> = mutableStateOf(false)
    val isSpeaking: MutableState<Boolean> = mutableStateOf(false)

    internal fun init() {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = tts?.setLanguage(Locale.getDefault())
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.language = Locale.US
                }
                tts?.setSpeechRate(0.95f)   // slightly slower than default — clearer for elderly listeners
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) { isSpeaking.value = true }
                    override fun onDone(utteranceId: String?) { isSpeaking.value = false }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) { isSpeaking.value = false }
                    override fun onError(utteranceId: String?, errorCode: Int) { isSpeaking.value = false }
                })
                isReady.value = true
            } else {
                Timber.w("TTS init failed: status=$status")
            }
        }
    }

    fun speak(text: String) {
        val engine = tts ?: return
        if (!isReady.value || text.isBlank()) return
        engine.stop()
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "u-${text.hashCode()}")
    }

    fun stop() {
        tts?.stop()
        isSpeaking.value = false
    }

    internal fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        isReady.value = false
        isSpeaking.value = false
    }
}

@Composable
fun rememberTtsController(): TtsController {
    val context = LocalContext.current
    val controller = remember(context) { TtsController(context) }
    DisposableEffect(controller) {
        controller.init()
        onDispose { controller.shutdown() }
    }
    return controller
}
