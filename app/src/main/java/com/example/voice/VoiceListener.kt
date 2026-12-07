package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

class VoiceListener(
    context: Context,
    private val onListeningStateChanged: (Boolean) -> Unit,
    private val onRmsChanged: ((Float) -> Unit)? = null,
    private val onResultText: (String) -> Unit,
    private val onErrorMessage: (String) -> Unit
) {
    private var recognizer: SpeechRecognizer? = null

    init {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        onListeningStateChanged(true)
                    }

                    override fun onBeginningOfSpeech() {}

                    override fun onRmsChanged(rmsdB: Float) {
                        onRmsChanged?.invoke(rmsdB)
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        onListeningStateChanged(false)
                        onRmsChanged?.invoke(0f)
                    }

                    override fun onError(error: Int) {
                        onListeningStateChanged(false)
                        onRmsChanged?.invoke(0f)
                        val msg = when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH -> "Seni tam anlayamadım, tekrar söyler misin?"
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Ses algılanmadı."
                            SpeechRecognizer.ERROR_AUDIO -> "Mikrofon ses hatası."
                            SpeechRecognizer.ERROR_NETWORK -> "İnternet bağlantısı zayıf."
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Mikrofon izni gerekiyor."
                            else -> "Ses algılama tekrar denenebilir."
                        }
                        onErrorMessage(msg)
                    }

                    override fun onResults(results: Bundle?) {
                        onListeningStateChanged(false)
                        onRmsChanged?.invoke(0f)
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val bestMatch = matches?.firstOrNull().orEmpty()
                        if (bestMatch.isNotBlank()) {
                            onResultText(bestMatch)
                        } else {
                            onErrorMessage("Ses boş döndü, tekrar dene.")
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {}

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }
        }
    }

    fun isAvailable(): Boolean = recognizer != null

    fun startListening() {
        val rec = recognizer
        if (rec == null) {
            onErrorMessage("Bu cihazda yerleşik ses tanıma servisi bulunamadı.")
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "tr-TR")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try {
            rec.startListening(intent)
        } catch (_: SecurityException) {
            onListeningStateChanged(false)
            onErrorMessage("Mikrofon izni verilmedi.")
        }
    }

    fun stopListening() {
        recognizer?.stopListening()
        onListeningStateChanged(false)
        onRmsChanged?.invoke(0f)
    }

    fun destroy() {
        recognizer?.destroy()
        recognizer = null
    }
}
