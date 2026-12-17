package com.example.media

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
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

    private val _voiceState = MutableStateFlow<VoiceCaptureState>(VoiceCaptureState.Idle)
    val voiceState: StateFlow<VoiceCaptureState> = _voiceState.asStateFlow()

    private val _speakingSceneId = MutableStateFlow<Long?>(null)
    val speakingSceneId: StateFlow<Long?> = _speakingSceneId.asStateFlow()

    fun isSpeechRecognitionAvailable(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(appContext)

    fun startWhisperCapture(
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

        val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
        speechRecognizer = recognizer

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _voiceState.value = VoiceCaptureState.Listening("")
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}

            override fun onError(error: Int) {
                val msg = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "تعذر التقاط الصوت من الميكروفون."
                    SpeechRecognizer.ERROR_NO_MATCH -> "لم يتم التعرف على كلام واضح، حاول الهمس مجدداً."
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "انتهى وقت الانتظار دون صوت."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "يلزم منح إذن الميكروفون."
                    else -> "توقف الالتقاط الصوتي (رمز $error)."
                }
                _voiceState.value = VoiceCaptureState.Error(msg)
            }

            override fun onResults(results: Bundle?) {
                val text = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                _voiceState.value = VoiceCaptureState.Idle
                if (text.isNotBlank()) {
                    onFinalResult(text)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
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
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
        }

        _voiceState.value = VoiceCaptureState.Listening("")
        recognizer.startListening(intent)
    }

    fun stopWhisperCapture() {
        runCatching {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
        if (_voiceState.value is VoiceCaptureState.Listening) {
            _voiceState.value = VoiceCaptureState.Idle
        }
    }

    fun clearVoiceError() {
        if (_voiceState.value is VoiceCaptureState.Error) {
            _voiceState.value = VoiceCaptureState.Idle
        }
    }

    fun toggleSceneTableRead(sceneId: Long, textToRead: String) {
        if (_speakingSceneId.value == sceneId) {
            stopTableRead()
            return
        }

        ensureTtsInitialized {
            val engine = tts ?: return@ensureTtsInitialized
            _speakingSceneId.value = sceneId
            engine.speak(textToRead, TextToSpeech.QUEUE_FLUSH, null, "scene_$sceneId")
        }
    }

    fun stopTableRead() {
        runCatching { tts?.stop() }
        _speakingSceneId.value = null
    }

    private fun ensureTtsInitialized(onReady: () -> Unit) {
        if (isTtsReady && tts != null) {
            onReady()
            return
        }

        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val arabicLocale = Locale("ar")
                val result = tts?.setLanguage(arabicLocale)
                if (result == TextToSpeech.LANG_MISSING_DATA ||
                    result == TextToSpeech.LANG_NOT_SUPPORTED
                ) {
                    tts?.language = Locale.getDefault()
                }
                tts?.setSpeechRate(0.95f)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        _speakingSceneId.value = null
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _speakingSceneId.value = null
                    }
                })
                isTtsReady = true
                onReady()
            } else {
                _speakingSceneId.value = null
            }
        }
    }

    fun release() {
        stopWhisperCapture()
        stopTableRead()
        runCatching { tts?.shutdown() }
        tts = null
        isTtsReady = false
    }
}
