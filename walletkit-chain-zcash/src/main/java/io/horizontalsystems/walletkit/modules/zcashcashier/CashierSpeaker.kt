package io.horizontalsystems.walletkit.modules.zcashcashier

import android.content.Context
import android.speech.tts.TextToSpeech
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
    private val tts = TextToSpeech(context.applicationContext) { status -> onInit(status) }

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

    /** Speaks the announcement of [order], after anything still being said. */
    fun announce(order: OrderState) {
        val language = (state as? SpeakerState.Ready)?.language ?: return
        val text = CashierVoice.forOrder(order, language) ?: return
        tts.speak(text, TextToSpeech.QUEUE_ADD, null, "cashier-" + utterance++)
    }

    fun release() {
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
