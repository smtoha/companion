package com.example.islamic

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import java.util.Locale

/**
 * Reads duas and prayer recitations aloud with the phone's text-to-speech engine.
 *
 * Order of preference:
 *  1. Arabic voice for the Arabic text, then the meaning in Bangla (or English).
 *  2. No Arabic voice: the Bangla pronunciation and meaning with a Bangla voice.
 *  3. Neither: the English pronunciation and meaning with an English voice.
 * When a voice is missing the user gets a short tip on how to install it, instead of silence.
 * Tapping play on the item that is already playing stops it.
 */
class DuaSpeaker(context: Context) : TextToSpeech.OnInitListener {
    private val appContext = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private var ready = false
    private var failed = false
    private var pending: (() -> Unit)? = null
    private var shownVoiceTip = false

    /** Id of the item being read right now, or null. Compose screens observe this. */
    val playingId = mutableStateOf<String?>(null)

    private val tts: TextToSpeech = TextToSpeech(appContext, this)

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) {
            failed = true
            pending = null
            toast("Text-to-speech isn't available on this phone. Install Google Speech Services from the Play Store.")
            return
        }
        ready = true
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {
                if (utteranceId?.endsWith(LAST_SUFFIX) == true) main.post { playingId.value = null }
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                main.post { playingId.value = null }
            }
            override fun onError(utteranceId: String?, errorCode: Int) {
                main.post { playingId.value = null }
            }
        })
        pending?.invoke()
        pending = null
    }

    private fun has(locale: Locale): Boolean = try {
        tts.isLanguageAvailable(locale) >= TextToSpeech.LANG_AVAILABLE
    } catch (_: Exception) {
        false
    }

    /**
     * Start reading [id], or stop it if it is already playing.
     */
    fun toggle(
        id: String,
        arabic: String,
        banglaPronunciation: String,
        englishPronunciation: String,
        banglaMeaning: String,
        englishMeaning: String,
        preferBangla: Boolean
    ) {
        if (playingId.value == id) {
            stop()
            return
        }
        if (failed) {
            toast("Text-to-speech isn't available on this phone.")
            return
        }
        val job = { speakNow(id, arabic, banglaPronunciation, englishPronunciation, banglaMeaning, englishMeaning, preferBangla) }
        if (!ready) {
            pending = job
            playingId.value = id
            return
        }
        job()
    }

    private fun speakNow(
        id: String,
        arabic: String,
        banglaPronunciation: String,
        englishPronunciation: String,
        banglaMeaning: String,
        englishMeaning: String,
        preferBangla: Boolean
    ) {
        val arabicLocale = Locale("ar")
        val banglaLocale = Locale("bn", "BD")
        val hasArabic = arabic.isNotBlank() && has(arabicLocale)
        val hasBangla = has(banglaLocale) || has(Locale("bn"))
        val useBanglaMeaning = preferBangla && hasBangla && banglaMeaning.isNotBlank()

        tts.stop()
        playingId.value = id
        when {
            hasArabic -> {
                tts.language = arabicLocale
                tts.setSpeechRate(0.85f)
                tts.speak(arabic, TextToSpeech.QUEUE_FLUSH, null, "${id}_ar")
                tts.language = if (useBanglaMeaning) banglaLocale else Locale.US
                tts.setSpeechRate(1.0f)
                val meaning = if (useBanglaMeaning) banglaMeaning else englishMeaning
                tts.speak(meaning, TextToSpeech.QUEUE_ADD, null, "$id$LAST_SUFFIX")
            }
            hasBangla && banglaPronunciation.isNotBlank() -> {
                tts.language = banglaLocale
                tts.setSpeechRate(0.9f)
                val text = listOf(banglaPronunciation, if (preferBangla) banglaMeaning else "")
                    .filter { it.isNotBlank() }.joinToString(" । ")
                tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "$id$LAST_SUFFIX")
                voiceTip()
            }
            else -> {
                tts.language = Locale.US
                tts.setSpeechRate(0.9f)
                val text = listOf(englishPronunciation, englishMeaning).filter { it.isNotBlank() }.joinToString(". ")
                tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "$id$LAST_SUFFIX")
                voiceTip()
            }
        }
    }

    private fun voiceTip() {
        if (shownVoiceTip) return
        shownVoiceTip = true
        toast("For the Arabic recitation, add the Arabic voice: Settings > Text-to-speech > Install voice data.")
    }

    /** Opens the phone's text-to-speech settings so the user can add the Arabic or Bangla voice. */
    fun openVoiceSettings(context: Context) {
        try {
            context.startActivity(Intent("com.android.settings.TTS_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            toast("Open Settings > Text-to-speech on your phone to add voices.")
        }
    }

    fun stop() {
        pending = null
        try {
            tts.stop()
        } catch (_: Exception) {
        }
        playingId.value = null
    }

    fun shutdown() {
        stop()
        try {
            tts.shutdown()
        } catch (_: Exception) {
        }
    }

    private fun toast(msg: String) {
        main.post { Toast.makeText(appContext, msg, Toast.LENGTH_LONG).show() }
    }

    private companion object {
        const val LAST_SUFFIX = "_last"
    }
}

/** The speaker for the Deen screen, so any dua or recitation card can play and show its state. */
val LocalDuaSpeaker = compositionLocalOf<DuaSpeaker?> { null }
