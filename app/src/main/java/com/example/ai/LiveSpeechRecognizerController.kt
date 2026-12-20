package com.example.ai

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import java.util.Locale

/**
 * Manages Android SpeechRecognizer on the main looper for real-time live speech-to-text
 * transcription with partial result streaming and clean interruption support.
 */
object LiveSpeechRecognizerController {

    private const val TAG = "LiveSpeechRecognizer"
    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var lastPartialText: String = ""

    fun isAvailable(context: Context): Boolean {
        return runCatching {
            SpeechRecognizer.isRecognitionAvailable(context.applicationContext)
        }.getOrDefault(false)
    }

    fun startListening(
        context: Context,
        onPartialTranscript: (String) -> Unit,
        onFinalTranscript: (String) -> Unit,
        onError: (String, Boolean) -> Unit
    ) {
        mainHandler.post {
            stopInternal()
            val appContext = context.applicationContext
            if (!isAvailable(appContext)) {
                onError("Live speech recognition unavailable on this device.", true)
                return@post
            }

            try {
                lastPartialText = ""
                val sr = SpeechRecognizer.createSpeechRecognizer(appContext)
                recognizer = sr

                sr.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) = Unit
                    override fun onBeginningOfSpeech() = Unit
                    override fun onRmsChanged(rmsdB: Float) = Unit
                    override fun onBufferReceived(buffer: ByteArray?) = Unit
                    override fun onEndOfSpeech() = Unit

                    override fun onError(error: Int) {
                        val partialBackup = lastPartialText.trim()
                        stopInternal()
                        if ((error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) &&
                            partialBackup.isNotEmpty()
                        ) {
                            onFinalTranscript(partialBackup)
                            return
                        }
                        val (msg, shouldFallback) = when (error) {
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                                "Microphone permission is required for live speech." to false
                            SpeechRecognizer.ERROR_NO_MATCH ->
                                "Did not catch speech. Tap Speak to try again or use Long Note." to false
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                                "Listening timed out. Tap Speak to speak again." to false
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                                "Speech recognizer is busy. Retrying or use Long Note." to true
                            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                "Live speech network unavailable; falling back to recorder." to true
                            else ->
                                "Live speech service unavailable ($error); use Long Note recorder." to true
                        }
                        Log.w(TAG, "SpeechRecognizer error=$error: $msg")
                        onError(msg, shouldFallback)
                    }

                    override fun onResults(results: Bundle?) {
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val best = matches?.firstOrNull()?.trim().orEmpty()
                            .ifBlank { lastPartialText.trim() }
                        stopInternal()
                        if (best.isNotEmpty()) {
                            onFinalTranscript(best)
                        } else {
                            onError("No speech detected. Try speaking again.", false)
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val partial = matches?.firstOrNull()?.trim().orEmpty()
                        if (partial.isNotEmpty()) {
                            lastPartialText = partial
                            onPartialTranscript(partial)
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    )
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2_200L)
                    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1_800L)
                }
                sr.startListening(intent)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start SpeechRecognizer", e)
                stopInternal()
                onError(e.localizedMessage ?: "Unable to start live speech.", true)
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            runCatching { recognizer?.stopListening() }
        }
    }

    fun cancelListening() {
        mainHandler.post {
            stopInternal()
        }
    }

    private fun stopInternal() {
        recognizer?.let { sr ->
            runCatching { sr.cancel() }
            runCatching { sr.destroy() }
        }
        recognizer = null
        lastPartialText = ""
    }
}
