package com.example.ai

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.ResponseBody
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import java.io.File
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class ElevenLabsAgentSummary(
    @param:Json(name = "agent_id") val agentId: String,
    val name: String? = null
)

@JsonClass(generateAdapter = true)
data class ElevenLabsAgentsListResponse(
    val agents: List<ElevenLabsAgentSummary> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ElevenLabsSignedUrlResponse(
    @param:Json(name = "signed_url") val signedUrl: String
)

@JsonClass(generateAdapter = true)
data class ElevenLabsVoiceSummary(
    @param:Json(name = "voice_id") val voiceId: String,
    val name: String? = null
)

@JsonClass(generateAdapter = true)
data class ElevenLabsVoicesResponse(
    val voices: List<ElevenLabsVoiceSummary> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ElevenLabsVoiceSettings(
    val stability: Double = 0.50,
    @param:Json(name = "similarity_boost") val similarityBoost: Double = 0.78,
    val style: Double = 0.15,
    @param:Json(name = "use_speaker_boost") val useSpeakerBoost: Boolean = true
)

@JsonClass(generateAdapter = true)
data class ElevenLabsTtsRequest(
    val text: String,
    @param:Json(name = "model_id") val modelId: String = "eleven_flash_v2_5",
    @param:Json(name = "voice_settings") val voiceSettings: ElevenLabsVoiceSettings = ElevenLabsVoiceSettings()
)

@JsonClass(generateAdapter = true)
data class ElevenLabsTranscriptionWord(
    val text: String? = null,
    val start: Double? = null,
    val end: Double? = null,
    val type: String? = null,
    @param:Json(name = "speaker_id") val speakerId: String? = null
)

@JsonClass(generateAdapter = true)
data class ElevenLabsTranscriptionResponse(
    val text: String? = null,
    @param:Json(name = "language_code") val languageCode: String? = null,
    @param:Json(name = "language_probability") val languageProbability: Double? = null,
    val words: List<ElevenLabsTranscriptionWord>? = null
)

@JsonClass(generateAdapter = true)
data class WsPingEventPayload(
    @param:Json(name = "event_id") val eventId: Long? = null
)

@JsonClass(generateAdapter = true)
data class WsAgentResponseEventPayload(
    @param:Json(name = "agent_response") val agentResponse: String? = null
)

@JsonClass(generateAdapter = true)
data class WsAgentCorrectionEventPayload(
    @param:Json(name = "corrected_agent_response") val correctedAgentResponse: String? = null
)

@JsonClass(generateAdapter = true)
data class WsErrorDetailPayload(
    val message: String? = null
)

@JsonClass(generateAdapter = true)
data class WsIncomingEnvelope(
    val type: String? = null,
    @param:Json(name = "event_id") val eventId: Long? = null,
    @param:Json(name = "ping_event") val pingEvent: WsPingEventPayload? = null,
    @param:Json(name = "agent_response") val agentResponse: String? = null,
    @param:Json(name = "agent_response_event") val agentResponseEvent: WsAgentResponseEventPayload? = null,
    @param:Json(name = "agent_response_correction_event") val agentResponseCorrectionEvent: WsAgentCorrectionEventPayload? = null,
    val message: String? = null,
    val error: WsErrorDetailPayload? = null
)

@JsonClass(generateAdapter = true)
data class WsOutgoingClientMessage(
    val type: String,
    val text: String? = null,
    @param:Json(name = "event_id") val eventId: Long? = null
)

interface ElevenLabsApiService {
    @GET("v1/convai/agents")
    suspend fun listAgents(
        @Header("xi-api-key") apiKey: String
    ): ElevenLabsAgentsListResponse

    @GET("v1/convai/conversation/get-signed-url")
    suspend fun getSignedUrl(
        @Header("xi-api-key") apiKey: String,
        @Query("agent_id") agentId: String
    ): ElevenLabsSignedUrlResponse

    @GET("v1/voices")
    suspend fun listVoices(
        @Header("xi-api-key") apiKey: String
    ): ElevenLabsVoicesResponse

    @POST("v1/text-to-speech/{voice_id}")
    suspend fun textToSpeech(
        @Header("xi-api-key") apiKey: String,
        @Path("voice_id") voiceId: String,
        @Body request: ElevenLabsTtsRequest
    ): ResponseBody

    @Multipart
    @POST("v1/speech-to-text")
    suspend fun speechToText(
        @Header("xi-api-key") apiKey: String,
        @Part file: MultipartBody.Part,
        @Part("model_id") modelId: RequestBody,
        @Part("tag_audio_events") tagAudioEvents: RequestBody
    ): ElevenLabsTranscriptionResponse
}

data class AgentConversationReply(
    val replyText: String,
    val agentName: String? = null,
    val sourceLabel: String,
    val usedLiveAgent: Boolean
)

data class AudioTranscriptionResult(
    val text: String,
    val languageCode: String?,
    val confidencePercent: Int?,
    val fileName: String
)

data class ElevenLabsConnectionInfo(
    val isApiKeyConfigured: Boolean,
    val agents: List<ElevenLabsAgentSummary>,
    val activeAgent: ElevenLabsAgentSummary?,
    val statusText: String
)

sealed interface ParsedWsEvent {
    data class Ping(val eventId: Long?) : ParsedWsEvent
    data class AgentResponse(val text: String) : ParsedWsEvent
    data class AgentError(val message: String) : ParsedWsEvent
    data object Other : ParsedWsEvent
}

object ElevenLabsAgentService {

    private const val TAG = "ElevenLabsAgentService"
    private const val BASE_URL = "https://api.elevenlabs.io/"
    private const val PLACEHOLDER_KEY = "MY_ELEVENLABS_API_KEY"
    const val MIKE_VOICE_ID = "r8TufvmR3IABF89eoRij"
    private const val STT_MODEL_ID = "scribe_v1"
    private const val WS_RESPONSE_TIMEOUT_MS = 12_000L

    @Volatile
    private var cachedAgent: ElevenLabsAgentSummary? = null

    @Volatile
    private var cachedVoiceId: String? = MIKE_VOICE_ID

    @Volatile
    private var activeMediaPlayer: MediaPlayer? = null

    @Volatile
    private var activeTempAudioFile: File? = null

    @Volatile
    private var activeRecorder: MediaRecorder? = null

    @Volatile
    private var activeRecordingFile: File? = null

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val incomingWsAdapter by lazy {
        moshi.adapter(WsIncomingEnvelope::class.java)
    }

    private val outgoingWsAdapter by lazy {
        moshi.adapter(WsOutgoingClientMessage::class.java)
    }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(45, TimeUnit.SECONDS)
            .build()
    }

    private val apiService: ElevenLabsApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(ElevenLabsApiService::class.java)
    }

    fun isElevenLabsConfigured(
        apiKey: String = BuildConfig.ELEVENLABS_API_KEY
    ): Boolean {
        val cleanKey = apiKey.trim()
        return cleanKey.isNotEmpty() && cleanKey != PLACEHOLDER_KEY
    }

    /**
     * Queries ElevenLabs ConvAI Agents (`GET v1/convai/agents`) and returns connection diagnostics.
     */
    suspend fun connectAndDiscoverAgents(
        preferredAgentId: String? = cachedAgent?.agentId,
        apiKey: String = BuildConfig.ELEVENLABS_API_KEY
    ): ElevenLabsConnectionInfo = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (!isElevenLabsConfigured(cleanKey)) {
            return@withContext ElevenLabsConnectionInfo(
                isApiKeyConfigured = false,
                agents = emptyList(),
                activeAgent = null,
                statusText = "Configure ELEVENLABS_API_KEY in the Secrets panel in AI Studio"
            )
        }

        return@withContext try {
            val resp = apiService.listAgents(cleanKey)
            val validAgents = resp.agents.filter { it.agentId.isNotBlank() }
            val chosen = validAgents.firstOrNull { it.agentId == preferredAgentId }
                ?: validAgents.firstOrNull()
            if (chosen != null) {
                cachedAgent = chosen
            }
            val label = when {
                chosen != null -> "Connected to ${chosen.name?.ifBlank { null } ?: chosen.agentId}"
                else -> "ElevenLabs Connected (Voice & Scribe STT Ready)"
            }
            ElevenLabsConnectionInfo(
                isApiKeyConfigured = true,
                agents = validAgents,
                activeAgent = chosen,
                statusText = label
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "ElevenLabs agent discovery failed: ${e.message}")
            ElevenLabsConnectionInfo(
                isApiKeyConfigured = true,
                agents = emptyList(),
                activeAgent = cachedAgent,
                statusText = "ElevenLabs API Ready (${e.localizedMessage ?: "Check network"})"
            )
        }
    }

    fun setActiveAgent(agent: ElevenLabsAgentSummary) {
        cachedAgent = agent
    }

    /**
     * Parses raw ElevenLabs Conversational AI WebSocket JSON events safely via Moshi.
     */
    fun parseAgentWebSocketEvent(rawJson: String): ParsedWsEvent {
        return try {
            val envelope = incomingWsAdapter.fromJson(rawJson) ?: return ParsedWsEvent.Other
            when (envelope.type) {
                "ping" -> {
                    val eventId = envelope.pingEvent?.eventId ?: envelope.eventId
                    ParsedWsEvent.Ping(eventId)
                }
                "agent_response" -> {
                    val responseText = envelope.agentResponseEvent?.agentResponse
                        ?.takeIf { it.isNotBlank() }
                        ?: envelope.agentResponse?.takeIf { it.isNotBlank() }
                    if (responseText != null) {
                        ParsedWsEvent.AgentResponse(responseText)
                    } else {
                        ParsedWsEvent.Other
                    }
                }
                "agent_response_correction" -> {
                    val corrected = envelope.agentResponseCorrectionEvent?.correctedAgentResponse
                        ?.takeIf { it.isNotBlank() }
                    if (corrected != null) ParsedWsEvent.AgentResponse(corrected) else ParsedWsEvent.Other
                }
                "error" -> {
                    val msg = envelope.message?.takeIf { it.isNotBlank() }
                        ?: envelope.error?.message?.takeIf { it.isNotBlank() }
                        ?: "ElevenLabs Agent returned an error."
                    ParsedWsEvent.AgentError(msg)
                }
                else -> ParsedWsEvent.Other
            }
        } catch (_: Exception) {
            ParsedWsEvent.Other
        }
    }

    internal fun parseTranscriptionResponse(
        response: ElevenLabsTranscriptionResponse,
        fileName: String
    ): AudioTranscriptionResult {
        val text = response.text?.trim().orEmpty()
        val confidence = response.languageProbability
            ?.coerceIn(0.0, 1.0)
            ?.let { (it * 100.0).toInt() }
        return AudioTranscriptionResult(
            text = text,
            languageCode = response.languageCode?.takeIf { it.isNotBlank() },
            confidencePercent = confidence,
            fileName = fileName
        )
    }

    internal fun resolveAudioMimeType(fileName: String): String {
        val lower = fileName.lowercase()
        return when {
            lower.endsWith(".mp3") -> "audio/mpeg"
            lower.endsWith(".wav") -> "audio/wav"
            lower.endsWith(".m4a") || lower.endsWith(".mp4") -> "audio/mp4"
            lower.endsWith(".ogg") || lower.endsWith(".oga") -> "audio/ogg"
            lower.endsWith(".webm") -> "audio/webm"
            lower.endsWith(".flac") -> "audio/flac"
            lower.endsWith(".aac") -> "audio/aac"
            else -> "audio/mp4"
        }
    }

    /**
     * Starts microphone audio recording to an M4A cache file for ElevenLabs Scribe transcription.
     */
    fun startMicrophoneRecording(context: Context): Result<File> {
        return try {
            cancelMicrophoneRecording()
            val outFile = File.createTempFile("mike_voice_", ".m4a", context.cacheDir)
            @Suppress("DEPRECATION")
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context.applicationContext)
            } else {
                MediaRecorder()
            }
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128_000)
                setAudioSamplingRate(44_100)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            activeRecorder = recorder
            activeRecordingFile = outFile
            Result.success(outFile)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start microphone recording: ${e.message}", e)
            cancelMicrophoneRecording()
            Result.failure(e)
        }
    }

    /**
     * Stops active microphone recording and returns the captured audio file.
     */
    fun stopMicrophoneRecording(): Result<File> {
        val recorder = activeRecorder
        val file = activeRecordingFile
        activeRecorder = null
        activeRecordingFile = null

        return try {
            if (recorder != null) {
                try {
                    recorder.stop()
                } finally {
                    recorder.release()
                }
            }
            if (file != null && file.exists() && file.length() > 0L) {
                Result.success(file)
            } else {
                file?.delete()
                Result.failure(IllegalStateException("Recorded audio was empty. Try speaking closer to the mic."))
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping recording: ${e.message}")
            file?.delete()
            Result.failure(e)
        }
    }

    fun cancelMicrophoneRecording() {
        try {
            activeRecorder?.let { rec ->
                runCatching { rec.stop() }
                runCatching { rec.release() }
            }
        } finally {
            activeRecorder = null
        }
        try {
            activeRecordingFile?.delete()
        } finally {
            activeRecordingFile = null
        }
    }

    /**
     * Copies a content Uri selected by the user and transcribes it via ElevenLabs Scribe (`POST v1/speech-to-text`).
     */
    suspend fun transcribeAudioUri(
        context: Context,
        uri: Uri,
        apiKey: String = BuildConfig.ELEVENLABS_API_KEY
    ): Result<AudioTranscriptionResult> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (!isElevenLabsConfigured(cleanKey)) {
            return@withContext Result.failure(
                IllegalStateException("Configure ELEVENLABS_API_KEY in the Secrets panel in AI Studio.")
            )
        }

        val displayName = resolveDisplayName(context, uri) ?: "audio_clip.m4a"
        val ext = displayName.substringAfterLast('.', "m4a").takeIf { it.isNotBlank() } ?: "m4a"
        var tempCopy: File? = null
        return@withContext try {
            tempCopy = File.createTempFile("scribe_upload_", ".$ext", context.cacheDir)
            val opened = context.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(IllegalStateException("Unable to read selected audio file."))
            opened.use { input ->
                tempCopy.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            val mimeType = context.contentResolver.getType(uri) ?: resolveAudioMimeType(displayName)
            transcribeAudioFile(
                audioFile = tempCopy,
                displayName = displayName,
                mimeType = mimeType,
                apiKey = cleanKey
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            runCatching { tempCopy?.delete() }
        }
    }

    /**
     * Transcribes a local audio file via ElevenLabs Speech-to-Text (`POST v1/speech-to-text`, `scribe_v1`).
     */
    suspend fun transcribeAudioFile(
        audioFile: File,
        displayName: String = audioFile.name,
        mimeType: String = resolveAudioMimeType(displayName),
        apiKey: String = BuildConfig.ELEVENLABS_API_KEY
    ): Result<AudioTranscriptionResult> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (!isElevenLabsConfigured(cleanKey)) {
            return@withContext Result.failure(
                IllegalStateException("Configure ELEVENLABS_API_KEY in the Secrets panel in AI Studio.")
            )
        }
        if (!audioFile.exists() || audioFile.length() == 0L) {
            return@withContext Result.failure(IllegalArgumentException("Audio file is empty or missing."))
        }

        return@withContext try {
            val mediaType = mimeType.toMediaTypeOrNull() ?: "audio/mp4".toMediaType()
            val fileBody = audioFile.asRequestBody(mediaType)
            val filePart = MultipartBody.Part.createFormData("file", displayName, fileBody)
            val modelBody = STT_MODEL_ID.toRequestBody("text/plain".toMediaType())
            val tagEventsBody = "true".toRequestBody("text/plain".toMediaType())

            val response = apiService.speechToText(
                apiKey = cleanKey,
                file = filePart,
                modelId = modelBody,
                tagAudioEvents = tagEventsBody
            )

            val parsed = parseTranscriptionResponse(response, displayName)
            if (parsed.text.isBlank()) {
                Result.failure(IllegalStateException("No speech detected in audio."))
            } else {
                Result.success(parsed)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "ElevenLabs Speech-to-Text failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull()
    }

    /**
     * Sends a prompt to the ElevenLabs Conversational AI Agent (if configured on the user's
     * ElevenLabs account) via signed WebSocket, with graceful fallback to contextual coaching.
     */
    suspend fun sendMessageToAgent(
        prompt: String,
        habitContextSummary: String,
        preferredAgentId: String? = cachedAgent?.agentId,
        apiKey: String = BuildConfig.ELEVENLABS_API_KEY
    ): AgentConversationReply = withContext(Dispatchers.IO) {
        val cleanPrompt = prompt.trim()
        val cleanKey = apiKey.trim()

        if (!isElevenLabsConfigured(cleanKey)) {
            return@withContext AgentConversationReply(
                replyText = buildContextualCoachFallback(cleanPrompt, habitContextSummary),
                agentName = null,
                sourceLabel = "Local Coach (Set ELEVENLABS_API_KEY in Secrets)",
                usedLiveAgent = false
            )
        }

        try {
            val agent = cachedAgent?.takeIf { preferredAgentId == null || it.agentId == preferredAgentId } ?: run {
                val listResp = apiService.listAgents(cleanKey)
                val valid = listResp.agents.filter { it.agentId.isNotBlank() }
                val matched = valid.firstOrNull { it.agentId == preferredAgentId } ?: valid.firstOrNull()
                if (matched != null) {
                    cachedAgent = matched
                }
                matched
            }

            if (agent == null) {
                return@withContext AgentConversationReply(
                    replyText = buildContextualCoachFallback(cleanPrompt, habitContextSummary),
                    agentName = "ElevenLabs Voice & STT",
                    sourceLabel = "ElevenLabs Voice & Scribe • Create a ConvAI Agent on elevenlabs.io for custom AI chat",
                    usedLiveAgent = false
                )
            }

            val signedUrlResp = apiService.getSignedUrl(
                apiKey = cleanKey,
                agentId = agent.agentId
            )

            val wsReply = exchangeSingleTurnOverWebSocket(
                signedUrl = signedUrlResp.signedUrl,
                userPrompt = if (habitContextSummary.isNotBlank()) {
                    "[App Context: $habitContextSummary] $cleanPrompt"
                } else {
                    cleanPrompt
                }
            )

            if (!wsReply.isNullOrBlank()) {
                AgentConversationReply(
                    replyText = wsReply,
                    agentName = agent.name?.takeIf { it.isNotBlank() } ?: "ElevenLabs Agent",
                    sourceLabel = "ElevenLabs AI Agent (${agent.name?.ifBlank { null } ?: "ConvAI"})",
                    usedLiveAgent = true
                )
            } else {
                AgentConversationReply(
                    replyText = buildContextualCoachFallback(cleanPrompt, habitContextSummary),
                    agentName = agent.name?.takeIf { it.isNotBlank() } ?: "ElevenLabs Agent",
                    sourceLabel = "ElevenLabs Coach Fallback",
                    usedLiveAgent = false
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "ElevenLabs Agent conversation fell back: ${e.message}")
            AgentConversationReply(
                replyText = buildContextualCoachFallback(cleanPrompt, habitContextSummary),
                agentName = cachedAgent?.name,
                sourceLabel = "Offline Coach Fallback",
                usedLiveAgent = false
            )
        }
    }

    private suspend fun exchangeSingleTurnOverWebSocket(
        signedUrl: String,
        userPrompt: String
    ): String? {
        val responseDeferred = CompletableDeferred<String?>()
        val request = Request.Builder().url(signedUrl).build()

        val ws = okHttpClient.newWebSocket(
            request,
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    val initJson = outgoingWsAdapter.toJson(
                        WsOutgoingClientMessage(type = "conversation_initiation_client_data")
                    )
                    webSocket.send(initJson)

                    val msgJson = outgoingWsAdapter.toJson(
                        WsOutgoingClientMessage(type = "user_message", text = userPrompt)
                    )
                    webSocket.send(msgJson)
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    when (val parsed = parseAgentWebSocketEvent(text)) {
                        is ParsedWsEvent.Ping -> {
                            val pong = outgoingWsAdapter.toJson(
                                WsOutgoingClientMessage(type = "pong", eventId = parsed.eventId)
                            )
                            webSocket.send(pong)
                        }
                        is ParsedWsEvent.AgentResponse -> {
                            if (!responseDeferred.isCompleted) {
                                responseDeferred.complete(parsed.text)
                            }
                        }
                        is ParsedWsEvent.AgentError -> {
                            Log.w(TAG, "Agent WS error: ${parsed.message}")
                            if (!responseDeferred.isCompleted) {
                                responseDeferred.complete(null)
                            }
                        }
                        ParsedWsEvent.Other -> Unit
                    }
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    Log.w(TAG, "Agent WS connection failed: ${t.message}")
                    if (!responseDeferred.isCompleted) {
                        responseDeferred.complete(null)
                    }
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    if (!responseDeferred.isCompleted) {
                        responseDeferred.complete(null)
                    }
                }
            }
        )

        return try {
            withTimeoutOrNull(WS_RESPONSE_TIMEOUT_MS) {
                responseDeferred.await()
            }
        } finally {
            try {
                ws.close(1000, "Turn complete")
            } catch (_: Exception) {
            }
        }
    }

    internal fun formatTextForNaturalSpeech(rawText: String): String {
        return rawText
            .replace(Regex("\\*\\*|__|`"), "")
            .replace(Regex("^#{1,6}\\s*", RegexOption.MULTILINE), "")
            .replace(Regex("^\\s*[-*•]\\s+", RegexOption.MULTILINE), "... ")
            .replace(Regex("\\s*\\n+\\s*"), "... ")
            .replace(Regex("\\s{2,}"), " ")
            .trim()
            .take(2400)
    }

    /**
     * Synthesizes speech using ElevenLabs TTS (`POST v1/text-to-speech/{voice_id}`)
     * locked to Mike's consistent voice identity (`MIKE_VOICE_ID = r8TufvmR3IABF89eoRij`).
     */
    suspend fun speakTextWithElevenLabs(
        context: Context,
        text: String,
        voiceId: String = MIKE_VOICE_ID,
        apiKey: String = BuildConfig.ELEVENLABS_API_KEY,
        onPlaybackFinished: () -> Unit = {}
    ): Result<String> = withContext(Dispatchers.IO) {
        val spokenText = formatTextForNaturalSpeech(text)
        val cleanKey = apiKey.trim()
        if (spokenText.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("No text to speak."))
        }
        if (!isElevenLabsConfigured(cleanKey)) {
            return@withContext Result.failure(
                IllegalStateException("Configure ELEVENLABS_API_KEY in the Secrets panel in AI Studio to enable Mike's voice.")
            )
        }

        val resolvedVoiceId = voiceId.trim().ifBlank { MIKE_VOICE_ID }
        try {
            val audioBody = apiService.textToSpeech(
                apiKey = cleanKey,
                voiceId = resolvedVoiceId,
                request = ElevenLabsTtsRequest(
                    text = spokenText,
                    voiceSettings = ElevenLabsVoiceSettings(
                        stability = 0.50,
                        similarityBoost = 0.78,
                        style = 0.15,
                        useSpeakerBoost = true
                    )
                )
            )

            stopAudioPlayback()

            val tempFile = File.createTempFile("mike_tts_", ".mp3", context.cacheDir)
            audioBody.byteStream().use { input ->
                tempFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            withContext(Dispatchers.Main) {
                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .setUsage(AudioAttributes.USAGE_ASSISTANT)
                            .build()
                    )
                    setDataSource(tempFile.absolutePath)
                    setOnCompletionListener {
                        stopAudioPlayback()
                        onPlaybackFinished()
                    }
                    setOnErrorListener { _, _, _ ->
                        stopAudioPlayback()
                        onPlaybackFinished()
                        true
                    }
                    prepare()
                    start()
                }
                activeMediaPlayer = player
                activeTempAudioFile = tempFile
            }

            Result.success("Mike speaking (ElevenLabs Voice $resolvedVoiceId)")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "ElevenLabs TTS failed: ${e.message}")
            Result.failure(e)
        }
    }

    fun stopAudioPlayback() {
        try {
            activeMediaPlayer?.let { mp ->
                if (mp.isPlaying) {
                    mp.stop()
                }
                mp.release()
            }
        } catch (_: Exception) {
        } finally {
            activeMediaPlayer = null
        }
        try {
            activeTempAudioFile?.delete()
        } catch (_: Exception) {
        } finally {
            activeTempAudioFile = null
        }
    }

    internal fun buildContextualCoachFallback(prompt: String, habitContextSummary: String): String {
        val lower = prompt.lowercase()
        val summaryLine = if (habitContextSummary.isNotBlank()) " ($habitContextSummary)" else ""
        return when {
            "urge" in lower || "crav" in lower || "tempt" in lower ->
                "Take three slow breaths right now. Cravings peak and pass like a wave within minutes—open Urge Wave or lock focus for 15 minutes$summaryLine."
            "focus" in lower || "work" in lower || "plan" in lower || "task" in lower ->
                "Pick your single highest-leverage Work task, start the Focus Timer for 25 minutes, and protect that block from distractions$summaryLine."
            else ->
                "Stay steady on your next small win today$summaryLine. Consistency beats intensity—mark one task complete to build momentum."
        }
    }
}
