package com.aetnox.cooking.ui.util

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import com.aetnox.cooking.data.remote.NetworkObserver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class VoiceCommand {
    NEXT,
    BACK,
    SPEAK_STEP,
    TIMER,
    STOP
}

/**
 * Кухонный Hands-Free голосовой ассистент.
 * Распознает wake-word «Cookin» и команды: дальше, назад, озвучь, таймер, стоп (RU/EN).
 * Локальная озвучка шага через TextToSpeech исключительно по команде «Cookin, озвучь».
 */
class CookingVoiceAssistant(
    private val context: Context,
    private val onCommand: (VoiceCommand) -> Unit,
    private val getStepTextToSpeak: () -> String
) {
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var pendingSpeech: String? = null
    private var ttsGeneration = 0

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _lastRecognizedText = MutableStateFlow<String?>(null)
    val lastRecognizedText: StateFlow<String?> = _lastRecognizedText.asStateFlow()

    private var shouldKeepListening = false

    // Счётчик подряд идущих ошибок распознавания — для экспоненциального backoff
    // перезапуска (иначе ERROR_NO_MATCH/тишина гоняет цикл каждые 500 мс и ест батарею)
    private var consecutiveErrors = 0

    // Время последней исполненной команды: partial- и final-результаты приходят парой
    // с почти одинаковым текстом — без дедупликации «дальше» срабатывало бы дважды
    private var lastCommandAtMs = 0L

    // TTS is bound lazily when hands-free is enabled, never during recipe entry.

    private fun initTts() {
        isTtsReady = false
        val generation = ++ttsGeneration
        tts = TextToSpeech(context.applicationContext) { status ->
            if (generation == ttsGeneration && status == TextToSpeech.SUCCESS) {
                val locale = if (AppLocaleManager.isEnglish) Locale.ENGLISH else Locale("ru")
                isTtsReady = tts?.setLanguage(locale)?.let { it >= TextToSpeech.LANG_AVAILABLE } == true
                if (isTtsReady) {
                    pendingSpeech?.let { tts?.speak(it, TextToSpeech.QUEUE_FLUSH, null, "step_tts") }
                }
                pendingSpeech = null
            }
        }
    }

    fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) return
        if (tts == null) initTts()
        stopListening()

        shouldKeepListening = true
        consecutiveErrors = 0
        val isOnline = NetworkObserver.isOnline(context)
        val recognizer = try {
            if (!isOnline && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) {
                runCatching { SpeechRecognizer.createOnDeviceSpeechRecognizer(context) }
                    .getOrElse { SpeechRecognizer.createSpeechRecognizer(context) }
            } else {
                SpeechRecognizer.createSpeechRecognizer(context)
            }
        } catch (_: Exception) {
            null
        }

        if (recognizer == null) {
            shouldKeepListening = false
            _isListening.value = false
            return
        }

        speechRecognizer = recognizer.apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    consecutiveErrors = 0
                    _isListening.value = true
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    _isListening.value = false
                }

                override fun onError(error: Int) {
                    _isListening.value = false
                    consecutiveErrors++
                    if (shouldKeepListening) {
                        restartListening()
                    }
                }

                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (!matches.isNullOrEmpty()) {
                        processRecognizedMatches(matches)
                    }
                    if (shouldKeepListening) {
                        restartListening()
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (!matches.isNullOrEmpty()) {
                        processRecognizedMatches(matches)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }

        startRecognizer()
    }

    private fun startRecognizer() {
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                val lang = if (AppLocaleManager.isEnglish) "en-US" else "ru-RU"
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang)
                if (!NetworkObserver.isOnline(context)) {
                    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                }
            }
            speechRecognizer?.startListening(intent)
            _isListening.value = true
        } catch (_: Exception) {
            _isListening.value = false
        }
    }

    private fun restartListening() {
        // Backoff: 500 мс -> 1 с -> 2 с -> ... -> макс 8 с между перезапусками при ошибках
        val delayMs = (500L shl consecutiveErrors.coerceAtMost(4)).coerceAtMost(8000L)
        Handler(Looper.getMainLooper()).postDelayed({
            if (shouldKeepListening) {
                startRecognizer()
            }
        }, delayMs)
    }

    fun stopListening() {
        shouldKeepListening = false
        _isListening.value = false
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        } catch (_: Exception) {}
        speechRecognizer = null
    }

    fun speakStepText() {
        if (tts == null) initTts()
        val raw = getStepTextToSpeak()
        val clean = raw.replace(Regex("""@\[([^]]+)\]|@\{([^}]+)\}|#\[([^]]+)\]"""), "$1$2")
            .replace(Regex("""\s+"""), " ")
            .trim()

        if (clean.isNotBlank()) {
            if (isTtsReady) tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "step_tts")
            else pendingSpeech = clean
        }
    }

    fun stopSpeaking() {
        pendingSpeech = null
        tts?.stop()
    }

    fun destroy() {
        ++ttsGeneration
        isTtsReady = false
        pendingSpeech = null
        stopListening()
        tts?.stop()
        tts?.shutdown()
        tts = null
    }

    private fun processRecognizedMatches(matches: List<String>) {
        for (raw in matches) {
            val text = raw.lowercase(Locale.getDefault()).trim()
            _lastRecognizedText.value = text

            val hasWakeWord = text.contains("cookin") || text.contains("кукин") ||
                    text.contains("кукинг") || text.contains("cooking") || text.contains("кук ин")

            if (hasWakeWord) {
                val cmd = when {
                    text.contains("дальше") || text.contains("вперед") || text.contains("следующ") ||
                            text.contains("next") || text.contains("forward") -> VoiceCommand.NEXT
                    text.contains("назад") || text.contains("предыдущ") ||
                            text.contains("back") || text.contains("previous") -> VoiceCommand.BACK
                    text.contains("озвучь") || text.contains("прочитай") || text.contains("скажи") ||
                            text.contains("speak") || text.contains("read") -> VoiceCommand.SPEAK_STEP
                    text.contains("таймер") || text.contains("старт") ||
                            text.contains("timer") || text.contains("start") -> VoiceCommand.TIMER
                    text.contains("стоп") || text.contains("пауза") || text.contains("хватит") ||
                            text.contains("stop") || text.contains("pause") -> VoiceCommand.STOP
                    else -> null
                }
                if (cmd != null) {
                    // Дедупликация: partial-фраза и финальный результат — одна команда
                    val now = android.os.SystemClock.uptimeMillis()
                    if (now - lastCommandAtMs < 800L) return
                    lastCommandAtMs = now
                    when (cmd) {
                        VoiceCommand.SPEAK_STEP -> speakStepText()
                        VoiceCommand.STOP -> stopSpeaking()
                        else -> {}
                    }
                    onCommand(cmd)
                    return
                }
            }
        }
    }
}
