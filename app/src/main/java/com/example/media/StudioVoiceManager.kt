package com.example.media

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.util.ArabicFormatters
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface VoiceCaptureState {
    data object Idle : VoiceCaptureState
    data class Listening(val partialText: String = "") : VoiceCaptureState
    data class Error(val message: String) : VoiceCaptureState
}

class StudioVoiceManager(private val appContext: Context) {

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var isTtsInitializing = false
    @Volatile
    private var isReleased = false
    private var pendingTtsAction: ((TextToSpeech) -> Unit)? = null
    private val sessionCounter = AtomicLong(0L)
    @Volatile
    private var activeFinalUtteranceId: String? = null
    @Volatile
    private var activeUtterancePrefix: String? = null

    private val _voiceState = MutableStateFlow<VoiceCaptureState>(VoiceCaptureState.Idle)
    val voiceState: StateFlow<VoiceCaptureState> = _voiceState.asStateFlow()

    private val _voiceRmsLevel = MutableStateFlow(0f)
    val voiceRmsLevel: StateFlow<Float> = _voiceRmsLevel.asStateFlow()

    private val _speakingSceneId = MutableStateFlow<Long?>(null)
    val speakingSceneId: StateFlow<Long?> = _speakingSceneId.asStateFlow()

    private val _speechRate = MutableStateFlow(0.95f)
    val speechRate: StateFlow<Float> = _speechRate.asStateFlow()

    private val _ttsError = MutableStateFlow<String?>(null)
    val ttsError: StateFlow<String?> = _ttsError.asStateFlow()

    fun isSpeechRecognitionAvailable(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(appContext)

    fun startWhisperCapture(
        languageTag: String = "ar-SA",
        onFinalResult: (String) -> Unit,
        onPartialResult: (String) -> Unit
    ) {
        if (!isSpeechRecognitionAvailable()) {
            _voiceState.value = VoiceCaptureState.Error(
                "التعرف الصوتي غير متوفر على هذا الجهاز؛ يمكنك الكتابة الحرة مباشرة."
            )
            return
        }

        stopWhisperCapture()
        stopTableRead()

        val recognizer = runCatching {
            SpeechRecognizer.createSpeechRecognizer(appContext)
        }.getOrNull()

        if (recognizer == null) {
            _voiceState.value = VoiceCaptureState.Error(
                "تعذر تهيئة خدمة التعرف الصوتي على هذا الجهاز."
            )
            return
        }

        speechRecognizer = recognizer

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                if (speechRecognizer !== recognizer) return
                _voiceState.value = VoiceCaptureState.Listening("")
            }

            override fun onBeginningOfSpeech() {}

            override fun onRmsChanged(rmsdB: Float) {
                if (speechRecognizer !== recognizer) return
                // Typical SpeechRecognizer RMS range is roughly -2 dB to 10 dB.
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                _voiceRmsLevel.value = normalized
            }

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                if (speechRecognizer !== recognizer) return
                _voiceRmsLevel.value = 0f
            }

            override fun onError(error: Int) {
                if (speechRecognizer !== recognizer) return
                val msg = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "تعذر التقاط الصوت من الميكروفون."
                    SpeechRecognizer.ERROR_NO_MATCH -> "لم يتم التعرف على كلام واضح، حاول الهمس مجدداً."
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "انتهى وقت الانتظار دون صوت."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "يلزم منح إذن الميكروفون."
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        "خدمة التعرف الصوتي على هذا الجهاز تتطلب اتصالاً أو حزمة لغة دون اتصال."
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "خدمة التعرف الصوتي مشغولة حالياً، حاول بعد لحظة."
                    SpeechRecognizer.ERROR_CLIENT -> "تم إيقاف جلسة الالتقاط الصوتي."
                    else -> "توقف الالتقاط الصوتي (رمز $error)."
                }
                destroyRecognizerOnly()
                _voiceRmsLevel.value = 0f
                _voiceState.value = VoiceCaptureState.Error(msg)
            }

            override fun onResults(results: Bundle?) {
                if (speechRecognizer !== recognizer) return
                val text = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                destroyRecognizerOnly()
                _voiceRmsLevel.value = 0f
                _voiceState.value = VoiceCaptureState.Idle
                if (text.isNotBlank()) {
                    onFinalResult(text)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                if (speechRecognizer !== recognizer) return
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                if (partial.isNotBlank()) {
                    _voiceState.value = VoiceCaptureState.Listening(partial)
                    onPartialResult(partial)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
        }

        _voiceState.value = VoiceCaptureState.Listening("")
        runCatching {
            recognizer.startListening(intent)
        }.onFailure {
            destroyRecognizerOnly()
            _voiceRmsLevel.value = 0f
            _voiceState.value = VoiceCaptureState.Error("تعذر بدء الاستماع الصوتي حالياً.")
        }
    }

    fun stopWhisperCapture() {
        destroyRecognizerOnly()
        _voiceRmsLevel.value = 0f
        if (_voiceState.value is VoiceCaptureState.Listening) {
            _voiceState.value = VoiceCaptureState.Idle
        }
    }

    private fun destroyRecognizerOnly() {
        val current = speechRecognizer
        speechRecognizer = null
        if (current != null) {
            runCatching { current.cancel() }
            runCatching { current.destroy() }
        }
    }

    fun clearVoiceError() {
        if (_voiceState.value is VoiceCaptureState.Error) {
            _voiceState.value = VoiceCaptureState.Idle
        }
    }

    fun setSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.6f, 1.5f)
        _speechRate.value = clamped
        runCatching { tts?.setSpeechRate(clamped) }
    }

    fun clearTtsError() {
        _ttsError.value = null
    }

    fun toggleSceneTableRead(sceneId: Long, textToRead: String) {
        if (_speakingSceneId.value == sceneId) {
            stopTableRead()
            return
        }

        val maxLen = runCatching { TextToSpeech.getMaxSpeechInputLength() }
            .getOrDefault(3500)
            .coerceIn(500, 3500)
        val chunks = ArabicFormatters.splitForTts(textToRead, maxLen)
        if (chunks.isEmpty()) return

        _ttsError.value = null
        val sessionId = sessionCounter.incrementAndGet()
        val prefix = "scene_${sceneId}_${sessionId}_"
        val finalId = "${prefix}${chunks.lastIndex}"

        activeUtterancePrefix = prefix
        activeFinalUtteranceId = finalId
        _speakingSceneId.value = sceneId

        ensureTtsInitialized { engine ->
            // Ignore stale queued action if another scene or stopTableRead took over.
            if (activeUtterancePrefix != prefix) return@ensureTtsInitialized
            engine.setSpeechRate(_speechRate.value)

            var allQueued = true
            chunks.forEachIndexed { index, chunk ->
                val queueMode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
                val utteranceId = "${prefix}$index"
                val status = engine.speak(chunk, queueMode, null, utteranceId)
                if (status != TextToSpeech.SUCCESS) {
                    allQueued = false
                }
            }
            if (!allQueued) {
                activeUtterancePrefix = null
                activeFinalUtteranceId = null
                _speakingSceneId.value = null
                _ttsError.value = "تعذر تشغيل القراءة الصوتية على هذا الجهاز."
            }
        }
    }

    fun stopTableRead() {
        pendingTtsAction = null
        activeUtterancePrefix = null
        activeFinalUtteranceId = null
        runCatching { tts?.stop() }
        _speakingSceneId.value = null
    }

    private fun ensureTtsInitialized(onReady: (TextToSpeech) -> Unit) {
        val existing = tts
        if (isTtsReady && existing != null) {
            onReady(existing)
            return
        }

        pendingTtsAction = onReady

        if (isTtsInitializing || isReleased) {
            return
        }

        isTtsInitializing = true
        var created: TextToSpeech? = null
        created = TextToSpeech(appContext) { status ->
            isTtsInitializing = false
            val engine = created ?: tts
            if (isReleased) {
                runCatching { engine?.shutdown() }
                return@TextToSpeech
            }
            if (status == TextToSpeech.SUCCESS && engine != null) {
                val arabicLocale = Locale.forLanguageTag("ar")
                val result = engine.setLanguage(arabicLocale)
                if (result == TextToSpeech.LANG_MISSING_DATA ||
                    result == TextToSpeech.LANG_NOT_SUPPORTED
                ) {
                    engine.language = Locale.getDefault()
                }
                engine.setSpeechRate(_speechRate.value)
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}

                    override fun onDone(utteranceId: String?) {
                        if (utteranceId != null && utteranceId == activeFinalUtteranceId) {
                            activeUtterancePrefix = null
                            activeFinalUtteranceId = null
                            _speakingSceneId.value = null
                        }
                    }

                    override fun onStop(utteranceId: String?, interrupted: Boolean) {
                        val prefix = activeUtterancePrefix
                        if (!interrupted && utteranceId != null && prefix != null && utteranceId.startsWith(prefix)) {
                            activeUtterancePrefix = null
                            activeFinalUtteranceId = null
                            _speakingSceneId.value = null
                        }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        handleUtteranceError(utteranceId)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        handleUtteranceError(utteranceId)
                    }
                })
                isTtsReady = true
                val action = pendingTtsAction
                pendingTtsAction = null
                action?.invoke(engine)
            } else {
                isTtsReady = false
                pendingTtsAction = null
                activeUtterancePrefix = null
                activeFinalUtteranceId = null
                _speakingSceneId.value = null
                _ttsError.value = "محرك القراءة الصوتية غير متاح حالياً على هذا الجهاز."
            }
        }
        if (isReleased) {
            runCatching { created?.shutdown() }
        } else {
            tts = created
        }
    }

    private fun handleUtteranceError(utteranceId: String?) {
        val prefix = activeUtterancePrefix
        if (utteranceId == null || (prefix != null && utteranceId.startsWith(prefix))) {
            activeUtterancePrefix = null
            activeFinalUtteranceId = null
            _speakingSceneId.value = null
            _ttsError.value = "توقفت القراءة الصوتية بسبب خطأ في محرك النطق."
        }
    }

    fun release() {
        isReleased = true
        stopWhisperCapture()
        stopTableRead()
        runCatching { tts?.shutdown() }
        tts = null
        isTtsReady = false
        isTtsInitializing = false
    }
}
