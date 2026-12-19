package io.horizontalsystems.walletkit.modules.zcashcashier

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/**
 * The phone's text-to-speech engine while the cashier screen is open: created when the screen
 * appears, shut down when it goes. It speaks with an installed voice that needs no network, in
 * the language [CashierVoice.pick] chooses.
 */
class CashierSpeaker(context: Context, private val appLanguage: String) {
    /** Unknown until the engine has started; then the language spoken, or none. */
    var state by mutableStateOf<SpeakerState>(SpeakerState.Starting)
        private set

    private var utterance = 0
    private val main = Handler(Looper.getMainLooper())

    // utterance id -> the order it announces and whom to tell once it was said; main thread only
    private val inFlight = mutableMapOf<String, Pair<String, (String) -> Unit>>()
    private val tts = TextToSpeech(context.applicationContext) { status -> onInit(status) }

    init {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit

            override fun onDone(utteranceId: String?) = finish(utteranceId, said = true)

            // an error is not retried: it would repeat on every screen update
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) = finish(utteranceId, said = true)

            override fun onError(utteranceId: String?, errorCode: Int) = finish(utteranceId, said = true)

            // cut off when the screen closed: not reported, so it is said when the screen is back
            override fun onStop(utteranceId: String?, interrupted: Boolean) = finish(utteranceId, said = false)
        })
    }

    // the engine calls back on its own thread
    private fun finish(utteranceId: String?, said: Boolean) {
        val id = utteranceId ?: return
        main.post {
            val (code, onSaid) = inFlight.remove(id) ?: return@post
            if (said) onSaid(code)
        }
    }

    private fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) {
            state = SpeakerState.Ready(null)
            return
        }
        val voices = tts.voices.orEmpty().filter { voice ->
            !voice.isNetworkConnectionRequired && TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in voice.features.orEmpty()
        }
        val options = voices.map { VoiceOption(it.locale.language, needsNetwork = false, installed = true) }
        val language = CashierVoice.pick(appLanguage, options)
        val voice = language?.let { lang -> voices.firstOrNull { it.locale.language.equals(lang.tag, ignoreCase = true) } }
        state = SpeakerState.Ready(if (voice != null && tts.setVoice(voice) == TextToSpeech.SUCCESS) language else null)
    }

    /**
     * Speaks the announcement of [order], after anything still being said, and calls [onSaid] with
     * its invoice code once it was said. While the engine is starting nothing happens and the
     * order stays the caller's to give again. When it cannot be said on this phone (no offline
     * voice, an amount the words do not cover), [onSaid] is called at once: retrying would not help.
     */
    fun announce(order: OrderState, onSaid: (String) -> Unit) {
        val ready = state as? SpeakerState.Ready ?: return
        val code = order.order.code
        if (inFlight.values.any { it.first == code }) return
        val text = ready.language?.let { CashierVoice.forOrder(order, it) }
        if (text == null) {
            onSaid(code)
            return
        }
        val id = "cashier-" + utterance++
        inFlight[id] = code to onSaid
        if (tts.speak(text, TextToSpeech.QUEUE_ADD, null, id) != TextToSpeech.SUCCESS) {
            inFlight.remove(id)
            onSaid(code)
        }
    }

    fun release() {
        inFlight.clear()
        tts.stop()
        tts.shutdown()
    }
}

sealed interface SpeakerState {
    data object Starting : SpeakerState
    data class Ready(val language: VoiceLanguage?) : SpeakerState
}

/** A speaker that lives as long as the composable that asked for it. */
@Composable
internal fun rememberCashierSpeaker(appLanguage: String): CashierSpeaker {
    val context = LocalContext.current
    val speaker = remember(context, appLanguage) { CashierSpeaker(context, appLanguage) }
    DisposableEffect(speaker) {
        onDispose { speaker.release() }
    }
    return speaker
}
