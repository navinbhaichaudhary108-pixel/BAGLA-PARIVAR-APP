package com.example.domain

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/**
 * Reliable native Android SpeechRecognizer + TextToSpeech bridge for Navin AI Live Voice Chat.
 *
 * Designed specifically for Gujarati (`gu-IN`), Hindi (`hi-IN`), and Indian English (`en-IN`):
 * - Always executes SpeechRecognizer calls on the Android main thread.
 * - Lazily initializes and auto-recovers SpeechRecognizer on busy/client errors.
 * - Resolves multi-tier TTS locale fallbacks when a regional voice pack is not yet installed.
 * - Invokes `onFallbackToDialog` cleanly if on-device SpeechRecognizer is unavailable.
 */
class NavinVoiceConversationBridge(
    private val context: Context,
    private val callbacks: Callbacks
) {
    interface Callbacks {
        fun onTtsReady(ready: Boolean)
        fun onTtsStart(utteranceId: String)
        fun onTtsDone(utteranceId: String)
        fun onTtsError(utteranceId: String)
        fun onListeningChanged(listening: Boolean)
        fun onPartialResult(partial: String)
        fun onFinalResult(text: String)
        fun onRecognitionError(errorCode: Int, recoverable: Boolean)
        fun onFallbackToDialog(bcp47: String)
    }

    private val appContext: Context = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    @Volatile
    private var ttsInitialized: Boolean = false
    @Volatile
    private var released: Boolean = false
    private var listeningActive: Boolean = false

    init {
        initTts()
    }

    private fun initTts() {
        runCatching {
            var engine: TextToSpeech? = null
            engine = TextToSpeech(appContext) { status ->
                if (released) {
                    runCatching { engine?.shutdown() }
                    return@TextToSpeech
                }
                if (status == TextToSpeech.SUCCESS) {
                    applyBestTtsLocale(engine, "gu-IN")
                    runCatching { engine?.setSpeechRate(0.96f) }
                    engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            if (released || utteranceId == null) return
                            mainHandler.post { callbacks.onTtsStart(utteranceId) }
                        }

                        override fun onDone(utteranceId: String?) {
                            if (released || utteranceId == null) return
                            mainHandler.post { callbacks.onTtsDone(utteranceId) }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            if (released || utteranceId == null) return
                            mainHandler.post { callbacks.onTtsError(utteranceId) }
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            if (released || utteranceId == null) return
                            mainHandler.post { callbacks.onTtsError(utteranceId) }
                        }
                    })
                    ttsInitialized = true
                    mainHandler.post { callbacks.onTtsReady(true) }
                } else {
                    ttsInitialized = false
                    mainHandler.post { callbacks.onTtsReady(false) }
                }
            }
            tts = engine
        }.onFailure {
            ttsInitialized = false
            mainHandler.post { callbacks.onTtsReady(false) }
        }
    }

    fun isTtsReady(): Boolean = ttsInitialized && tts != null && !released

    fun speak(utteranceId: String, rawText: String, bcp47Locale: String): Boolean {
        if (released) return false
        val engine = tts
        if (!ttsInitialized || engine == null) return false
        val sanitized = SarthiTextSanitizer.sanitizeForTts(rawText).take(3500).trim()
        if (sanitized.isBlank()) return false

        applyBestTtsLocale(engine, bcp47Locale)
        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
        }
        val result = runCatching {
            engine.stop()
            engine.speak(sanitized, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        }.getOrDefault(TextToSpeech.ERROR)
        return result == TextToSpeech.SUCCESS
    }

    fun stopSpeaking() {
        runCatching { tts?.stop() }
    }

    fun startListening(bcp47Locale: String) {
        if (released) return
        runOnMain {
            if (released) return@runOnMain
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                listeningActive = false
                callbacks.onListeningChanged(false)
                callbacks.onFallbackToDialog(bcp47Locale)
                return@runOnMain
            }

            stopSpeaking()
            val recognizer = ensureSpeechRecognizer(forceRecreate = false)
            if (recognizer == null) {
                listeningActive = false
                callbacks.onListeningChanged(false)
                callbacks.onFallbackToDialog(bcp47Locale)
                return@runOnMain
            }

            runCatching { recognizer.cancel() }
            attachListener(recognizer, bcp47Locale)

            val intent = buildSpeechIntent(bcp47Locale, context.packageName)
            val started = runCatching {
                recognizer.startListening(intent)
                true
            }.getOrDefault(false)

            if (started) {
                listeningActive = true
                callbacks.onListeningChanged(true)
            } else {
                // Attempt one clean recreate before falling back to system RecognizerIntent dialog
                val fresh = ensureSpeechRecognizer(forceRecreate = true)
                val retryOk = fresh != null && runCatching {
                    attachListener(fresh, bcp47Locale)
                    fresh.startListening(intent)
                    true
                }.getOrDefault(false)
                if (retryOk) {
                    listeningActive = true
                    callbacks.onListeningChanged(true)
                } else {
                    listeningActive = false
                    callbacks.onListeningChanged(false)
                    callbacks.onFallbackToDialog(bcp47Locale)
                }
            }
        }
    }

    fun stopListening() {
        runOnMain {
            listeningActive = false
            runCatching { speechRecognizer?.cancel() }
            callbacks.onListeningChanged(false)
        }
    }

    fun release() {
        released = true
        runOnMain {
            listeningActive = false
            runCatching {
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
            }
            speechRecognizer = null
        }
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ttsInitialized = false
    }

    private fun ensureSpeechRecognizer(forceRecreate: Boolean): SpeechRecognizer? {
        if (forceRecreate) {
            runCatching {
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
            }
            speechRecognizer = null
        }
        if (speechRecognizer == null) {
            speechRecognizer = runCatching {
                SpeechRecognizer.createSpeechRecognizer(context)
            }.getOrNull()
        }
        return speechRecognizer
    }

    private fun attachListener(recognizer: SpeechRecognizer, bcp47Locale: String) {
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                if (released) return
                listeningActive = true
                callbacks.onListeningChanged(true)
            }

            override fun onBeginningOfSpeech() {
                if (released) return
                listeningActive = true
                callbacks.onListeningChanged(true)
            }

            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                if (released) return
                listeningActive = false
                callbacks.onListeningChanged(false)
            }

            override fun onError(error: Int) {
                if (released) return
                listeningActive = false
                callbacks.onListeningChanged(false)
                val shouldResetEngine = error == SpeechRecognizer.ERROR_CLIENT ||
                    error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY ||
                    error == SpeechRecognizer.ERROR_AUDIO ||
                    error == SpeechRecognizer.ERROR_SERVER
                if (shouldResetEngine) {
                    runCatching {
                        speechRecognizer?.cancel()
                        speechRecognizer?.destroy()
                    }
                    speechRecognizer = null
                }
                val recoverable = error == SpeechRecognizer.ERROR_NO_MATCH ||
                    error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                if (error == SpeechRecognizer.ERROR_CLIENT || error == SpeechRecognizer.ERROR_AUDIO) {
                    callbacks.onFallbackToDialog(bcp47Locale)
                } else {
                    callbacks.onRecognitionError(error, recoverable)
                }
            }

            override fun onResults(results: Bundle?) {
                if (released) return
                listeningActive = false
                callbacks.onListeningChanged(false)
                val spoken = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (spoken.isNotBlank()) {
                    callbacks.onFinalResult(spoken)
                } else {
                    callbacks.onRecognitionError(SpeechRecognizer.ERROR_NO_MATCH, recoverable = true)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                if (released) return
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotBlank()) {
                    callbacks.onPartialResult(partial)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    companion object {
        /**
         * Ordered TTS locale preference chain for Gujarati, Hindi, and English.
         * Ensures graceful playback even on devices missing the Gujarati voice pack.
         */
        fun resolveTtsLocaleCandidates(bcp47: String): List<Locale> {
            val normalized = bcp47.trim().lowercase(Locale.ROOT)
            return when {
                normalized.startsWith("gu") -> listOf(
                    Locale("gu", "IN"),
                    Locale("gu"),
                    Locale("hi", "IN"),
                    Locale("en", "IN"),
                    Locale.getDefault()
                )
                normalized.startsWith("hi") -> listOf(
                    Locale("hi", "IN"),
                    Locale("hi"),
                    Locale("en", "IN"),
                    Locale.getDefault()
                )
                else -> listOf(
                    Locale("en", "IN"),
                    Locale.US,
                    Locale.ENGLISH,
                    Locale.getDefault()
                )
            }
        }

        private fun applyBestTtsLocale(engine: TextToSpeech?, bcp47: String) {
            if (engine == null) return
            for (candidate in resolveTtsLocaleCandidates(bcp47)) {
                val res = runCatching { engine.setLanguage(candidate) }
                    .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
                if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                    return
                }
            }
        }

        fun buildSpeechIntent(bcp47Locale: String, callingPackage: String): Intent {
            return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, bcp47Locale)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, bcp47Locale)
                putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, callingPackage)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1800L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
            }
        }
    }
}
