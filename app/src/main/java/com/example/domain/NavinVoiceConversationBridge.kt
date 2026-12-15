package com.example.domain

import android.content.Context
import android.content.Intent
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.io.File
import java.util.Locale

/**
 * Reliable native Android SpeechRecognizer + MediaRecorder Audio-to-Gemini Fallback + TextToSpeech
 * bridge for Navin AI Live Voice Chat.
 *
 * Designed specifically for Gujarati (`gu-IN`), Hindi (`hi-IN`), and Indian English (`en-IN`):
 * - Enforces strict state locking (`isStarting` / `listeningActive` / `speakingActive`) to prevent
 *   concurrent `startListening()` calls and `ERROR_RECOGNIZER_BUSY` (error code 8).
 * - Always cancels + destroys the previous `SpeechRecognizer` and waits 250ms before creating a
 *   fresh instance on the Main UI thread.
 * - Silently resets and retries once after 300ms on `ERROR_RECOGNIZER_BUSY` or `ERROR_CLIENT`.
 * - Seamlessly falls back to short `MediaRecorder` (`audio/mp4`) capture sent directly to Gemini
 *   if Android `SpeechRecognizer` is unavailable or remains busy after retry.
 * - Immediately cancels/pauses the microphone whenever `speak(...)` starts so TTS never collides
 *   with active recognition.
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
        fun onAudioRecorded(audioBytes: ByteArray, mimeType: String, bcp47Locale: String)
        fun onRecognitionError(errorCode: Int, recoverable: Boolean)
        fun onFallbackToDialog(bcp47: String)
    }

    private val appContext: Context = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private var speechRecognizer: SpeechRecognizer? = null
    private var mediaRecorder: MediaRecorder? = null
    private var audioOutputFile: File? = null
    private var activeLocale: String = "gu-IN"

    private var tts: TextToSpeech? = null

    @Volatile
    private var ttsInitialized: Boolean = false

    @Volatile
    private var released: Boolean = false

    // Strict main-thread session state locks
    private var isStarting: Boolean = false
    private var listeningActive: Boolean = false
    private var speakingActive: Boolean = false
    private var recordingAudioFallback: Boolean = false
    private var busyRetryAttempted: Boolean = false
    private var sessionToken: Int = 0

    private var pendingStartRunnable: Runnable? = null
    private var pendingRetryRunnable: Runnable? = null
    private var audioAutoStopRunnable: Runnable? = null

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
                            mainHandler.post {
                                speakingActive = true
                                callbacks.onTtsStart(utteranceId)
                            }
                        }

                        override fun onDone(utteranceId: String?) {
                            if (released || utteranceId == null) return
                            mainHandler.post {
                                speakingActive = false
                                callbacks.onTtsDone(utteranceId)
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            if (released || utteranceId == null) return
                            mainHandler.post {
                                speakingActive = false
                                callbacks.onTtsError(utteranceId)
                            }
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            if (released || utteranceId == null) return
                            mainHandler.post {
                                speakingActive = false
                                callbacks.onTtsError(utteranceId)
                            }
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

    fun isRecordingAudioFallback(): Boolean = recordingAudioFallback

    fun speak(utteranceId: String, rawText: String, bcp47Locale: String): Boolean {
        if (released) return false
        val engine = tts
        if (!ttsInitialized || engine == null) return false
        val sanitized = SarthiTextSanitizer.sanitizeForTts(rawText).take(3500).trim()
        if (sanitized.isBlank()) return false

        // Always pause/cancel the microphone immediately before Navin AI speaks
        runOnMain {
            cancelAllMicActivityInternal(notifyUi = true)
            speakingActive = true
        }

        applyBestTtsLocale(engine, bcp47Locale)
        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
        }
        val result = runCatching {
            engine.stop()
            engine.speak(sanitized, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        }.getOrDefault(TextToSpeech.ERROR)
        if (result != TextToSpeech.SUCCESS) {
            runOnMain { speakingActive = false }
            return false
        }
        return true
    }

    fun stopSpeaking() {
        runOnMain { speakingActive = false }
        runCatching { tts?.stop() }
    }

    fun startListening(bcp47Locale: String) {
        if (released) return
        runOnMain {
            if (released) return@runOnMain

            // Strict concurrency lock: never fire duplicate startListening() while already starting/listening/speaking
            if (isStarting || listeningActive || recordingAudioFallback || speakingActive) {
                return@runOnMain
            }

            activeLocale = bcp47Locale
            busyRetryAttempted = false
            isStarting = true
            sessionToken += 1
            val currentToken = sessionToken

            cancelPendingRunnables()
            stopSpeaking()
            destroySpeechRecognizerInternal()
            abortAudioFallbackInternal()

            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                isStarting = false
                startAudioFallbackCaptureInternal(bcp47Locale, currentToken)
                return@runOnMain
            }

            // Always wait 250ms after cancel()+destroy() before recreating & starting SpeechRecognizer
            val startRunnable = Runnable {
                pendingStartRunnable = null
                if (released || currentToken != sessionToken || speakingActive) {
                    isStarting = false
                    return@Runnable
                }
                launchFreshSpeechRecognizer(bcp47Locale, currentToken)
            }
            pendingStartRunnable = startRunnable
            mainHandler.postDelayed(startRunnable, RECREATE_DELAY_MS)
        }
    }

    /**
     * When the audio-to-Gemini MediaRecorder fallback is active, tapping the mic button again
     * immediately stops recording and sends the captured audio bytes to Gemini for transcription.
     */
    fun finishAudioFallbackAndSubmit() {
        runOnMain {
            if (!recordingAudioFallback) return@runOnMain
            completeAudioFallbackAndEmit()
        }
    }

    fun stopListening() {
        runOnMain {
            cancelAllMicActivityInternal(notifyUi = true)
        }
    }

    fun release() {
        released = true
        runOnMain {
            cancelAllMicActivityInternal(notifyUi = false)
            speakingActive = false
        }
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ttsInitialized = false
    }

    private fun launchFreshSpeechRecognizer(bcp47Locale: String, token: Int) {
        if (released || token != sessionToken || speakingActive) {
            isStarting = false
            return
        }

        destroySpeechRecognizerInternal()
        val fresh = runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
        if (fresh == null) {
            isStarting = false
            startAudioFallbackCaptureInternal(bcp47Locale, token)
            return
        }

        speechRecognizer = fresh
        attachListener(fresh, bcp47Locale, token)

        val intent = buildSpeechIntent(bcp47Locale, context.packageName)
        val started = runCatching {
            fresh.startListening(intent)
            true
        }.getOrDefault(false)

        if (started) {
            isStarting = false
            listeningActive = true
            callbacks.onListeningChanged(true)
        } else {
            destroySpeechRecognizerInternal()
            if (!busyRetryAttempted) {
                scheduleSilentBusyRetry(bcp47Locale, token)
            } else {
                isStarting = false
                startAudioFallbackCaptureInternal(bcp47Locale, token)
            }
        }
    }

    private fun scheduleSilentBusyRetry(bcp47Locale: String, token: Int) {
        busyRetryAttempted = true
        isStarting = true
        listeningActive = false
        cancelPendingRunnables()
        destroySpeechRecognizerInternal()

        val retryRunnable = Runnable {
            pendingRetryRunnable = null
            if (released || token != sessionToken || speakingActive) {
                isStarting = false
                return@Runnable
            }
            launchFreshSpeechRecognizer(bcp47Locale, token)
        }
        pendingRetryRunnable = retryRunnable
        mainHandler.postDelayed(retryRunnable, BUSY_RETRY_DELAY_MS)
    }

    private fun startAudioFallbackCaptureInternal(bcp47Locale: String, token: Int) {
        if (released || token != sessionToken || speakingActive) return
        abortAudioFallbackInternal()

        val outFile = File(context.cacheDir, "navin_voice_fallback_${System.currentTimeMillis()}.m4a")
        val recorder = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioChannels(1)
                setAudioSamplingRate(16_000)
                setAudioEncodingBitRate(32_000)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
        }.getOrNull()

        if (recorder == null) {
            runCatching { outFile.delete() }
            listeningActive = false
            recordingAudioFallback = false
            isStarting = false
            callbacks.onListeningChanged(false)
            callbacks.onFallbackToDialog(bcp47Locale)
            return
        }

        mediaRecorder = recorder
        audioOutputFile = outFile
        recordingAudioFallback = true
        listeningActive = true
        isStarting = false
        callbacks.onListeningChanged(true)
        callbacks.onPartialResult(
            if (bcp47Locale.startsWith("gu", ignoreCase = true)) {
                "ઓડિયો રેકોર્ડ થાય છે... પૂરું થયે ફરી ટૅપ કરો"
            } else {
                "Recording audio... Tap again when done"
            }
        )

        val autoStop = Runnable {
            audioAutoStopRunnable = null
            if (recordingAudioFallback && token == sessionToken && !released) {
                completeAudioFallbackAndEmit()
            }
        }
        audioAutoStopRunnable = autoStop
        mainHandler.postDelayed(autoStop, AUDIO_FALLBACK_MAX_MS)
    }

    private fun completeAudioFallbackAndEmit() {
        audioAutoStopRunnable?.let { mainHandler.removeCallbacks(it) }
        audioAutoStopRunnable = null

        val recorder = mediaRecorder
        val file = audioOutputFile
        val locale = activeLocale
        mediaRecorder = null
        audioOutputFile = null
        recordingAudioFallback = false
        listeningActive = false
        isStarting = false
        callbacks.onListeningChanged(false)

        val stoppedOk = runCatching {
            recorder?.stop()
            true
        }.getOrDefault(false)
        runCatching { recorder?.release() }

        val bytes = if (stoppedOk && file != null && file.exists()) {
            runCatching { file.readBytes() }.getOrNull()
        } else {
            null
        }
        runCatching { file?.delete() }

        if (bytes != null && bytes.size > 512) {
            callbacks.onAudioRecorded(bytes, "audio/mp4", locale)
        } else {
            callbacks.onRecognitionError(SpeechRecognizer.ERROR_NO_MATCH, recoverable = true)
        }
    }

    private fun abortAudioFallbackInternal() {
        audioAutoStopRunnable?.let { mainHandler.removeCallbacks(it) }
        audioAutoStopRunnable = null
        val recorder = mediaRecorder
        val file = audioOutputFile
        mediaRecorder = null
        audioOutputFile = null
        recordingAudioFallback = false
        if (recorder != null) {
            runCatching { recorder.stop() }
            runCatching { recorder.release() }
        }
        runCatching { file?.delete() }
    }

    private fun cancelPendingRunnables() {
        pendingStartRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingStartRunnable = null
        pendingRetryRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingRetryRunnable = null
        audioAutoStopRunnable?.let { mainHandler.removeCallbacks(it) }
        audioAutoStopRunnable = null
    }

    private fun destroySpeechRecognizerInternal() {
        val current = speechRecognizer
        speechRecognizer = null
        if (current != null) {
            runCatching { current.cancel() }
            runCatching { current.destroy() }
        }
    }

    private fun cancelAllMicActivityInternal(notifyUi: Boolean) {
        sessionToken += 1
        cancelPendingRunnables()
        isStarting = false
        val wasListening = listeningActive || recordingAudioFallback
        listeningActive = false
        destroySpeechRecognizerInternal()
        abortAudioFallbackInternal()
        if (notifyUi && wasListening) {
            callbacks.onListeningChanged(false)
        }
    }

    private fun attachListener(recognizer: SpeechRecognizer, bcp47Locale: String, token: Int) {
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                if (released || token != sessionToken) return
                isStarting = false
                listeningActive = true
                callbacks.onListeningChanged(true)
            }

            override fun onBeginningOfSpeech() {
                if (released || token != sessionToken) return
                isStarting = false
                listeningActive = true
                callbacks.onListeningChanged(true)
            }

            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                if (released || token != sessionToken) return
                listeningActive = false
                callbacks.onListeningChanged(false)
            }

            override fun onError(error: Int) {
                if (released || token != sessionToken) return
                listeningActive = false

                // Auto-recover silently once on ERROR_RECOGNIZER_BUSY (8) or ERROR_CLIENT (5)
                if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY || error == SpeechRecognizer.ERROR_CLIENT) {
                    destroySpeechRecognizerInternal()
                    if (!busyRetryAttempted && !speakingActive) {
                        scheduleSilentBusyRetry(bcp47Locale, token)
                        return
                    }
                    // Second busy/client failure -> seamlessly switch to MediaRecorder audio-to-Gemini fallback
                    isStarting = false
                    startAudioFallbackCaptureInternal(bcp47Locale, token)
                    return
                }

                isStarting = false
                callbacks.onListeningChanged(false)

                if (error == SpeechRecognizer.ERROR_AUDIO || error == SpeechRecognizer.ERROR_SERVER) {
                    destroySpeechRecognizerInternal()
                    startAudioFallbackCaptureInternal(bcp47Locale, token)
                    return
                }

                val recoverable = error == SpeechRecognizer.ERROR_NO_MATCH ||
                    error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                callbacks.onRecognitionError(error, recoverable)
            }

            override fun onResults(results: Bundle?) {
                if (released || token != sessionToken) return
                isStarting = false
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
                if (released || token != sessionToken) return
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
        private const val RECREATE_DELAY_MS = 250L
        private const val BUSY_RETRY_DELAY_MS = 300L
        private const val AUDIO_FALLBACK_MAX_MS = 12_000L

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
