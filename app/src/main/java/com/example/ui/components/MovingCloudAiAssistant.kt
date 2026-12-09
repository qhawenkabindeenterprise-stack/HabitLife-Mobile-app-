package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.ai.AiAssistantTracker
import com.example.ai.ElevenLabsAgentService
import com.example.ai.ElevenLabsAgentSummary
import com.example.ui.theme.CoralWarning
import com.example.ui.theme.GlowSky
import com.example.ui.theme.LilacAccent
import com.example.ui.theme.LilacLight
import com.example.ui.theme.LilacPrimary
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.TextMutedLavender
import com.example.ui.theme.TextWhite
import com.example.ui.theme.TwilightBorder
import com.example.ui.theme.TwilightSurface
import com.example.ui.theme.TwilightSurfaceElevated
import com.example.ui.viewmodel.AscendUiState
import kotlinx.coroutines.delay
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Animated 3D-perspective glowing blue particle-wave orb icon for Mike AI Assistant.
 */
@Composable
fun BlueParticleWaveIcon(
    modifier: Modifier = Modifier
) {
    var animateWave by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(1600L)
        animateWave = true
    }

    val wavePhase = if (animateWave) {
        val infiniteTransition = rememberInfiniteTransition(label = "particleWaveTransition")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "particleWavePhase"
        ).value
    } else {
        0f
    }

    val backdropBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF010308),
                Color(0xFF030B1A),
                Color(0xFF020712)
            )
        )
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        drawRect(brush = backdropBrush)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF0EA5E9).copy(alpha = 0.28f),
                    Color(0xFF1D4ED8).copy(alpha = 0.14f),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, h * 0.62f),
                radius = w * 0.6f
            ),
            radius = w * 0.6f,
            center = Offset(w * 0.5f, h * 0.62f)
        )

        val rows = 5
        val cols = 12

        for (row in 0 until rows) {
            val depth = row.toFloat() / (rows - 1).toFloat()
            val baseY = h * (0.44f + depth * 0.42f)
            val amplitude = h * (0.10f + depth * 0.08f)
            val rowAlpha = 0.35f + depth * 0.60f
            val dotRadius = (0.9f + depth * 0.9f).dp.toPx()

            for (col in 0 until cols) {
                val u = col.toFloat() / (cols - 1).toFloat()
                val spread = 0.72f + depth * 0.42f
                val x = w * 0.5f + (u - 0.5f) * w * spread

                val waveVal = sin(u * 4.8f + wavePhase + row * 0.55f) * 0.65f +
                    cos(u * 3.1f - wavePhase * 0.85f + row * 0.9f) * 0.35f
                val y = baseY - waveVal * amplitude

                val crestFactor = ((waveVal + 1f) * 0.5f).coerceIn(0f, 1f)
                val particleColor = when {
                    crestFactor > 0.72f -> Color(0xFF7DD3FC)
                    crestFactor > 0.45f -> Color(0xFF38BDF8)
                    else -> Color(0xFF1D4ED8)
                }

                if (crestFactor > 0.55f || depth > 0.7f) {
                    drawCircle(
                        color = particleColor.copy(alpha = rowAlpha * 0.25f),
                        radius = dotRadius * 2.2f,
                        center = Offset(x, y)
                    )
                }

                drawCircle(
                    color = particleColor.copy(alpha = (rowAlpha * (0.55f + 0.45f * crestFactor)).coerceIn(0f, 1f)),
                    radius = dotRadius,
                    center = Offset(x, y)
                )
            }
        }
    }
}

/**
 * Bottom-left AI Assistant button featuring the animated blue particle-wave orb icon
 * and text label "Mike".
 */
@Composable
fun MovingCloudAiAssistantButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = Color(0xFF040814),
        border = BorderStroke(1.4.dp, Color(0xFF38BDF8).copy(alpha = 0.7f)),
        shadowElevation = 0.dp,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(28.dp))
            .clickable(onClick = onClick)
            .semantics { contentDescription = "Mike AI Assistant" }
            .testTag("ai_assistant_cloud_fab")
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF010308))
            ) {
                BlueParticleWaveIcon(modifier = Modifier.fillMaxSize())
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = "Mike",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFE0F2FE),
                letterSpacing = 0.3.sp
            )
        }
    }
}

/**
 * Interactive Gemini-backed Mike AI Assistant modal powered by Firebase AI Logic,
 * with optional voice transcription & playback support.
 */
@Composable
fun AiAssistantQuickDialog(
    uiState: AscendUiState,
    onDismiss: () -> Unit,
    onOpenTimerCoach: () -> Unit,
    onOpenUrgeSurfer: () -> Unit,
    onConnectElevenLabs: () -> Unit = {},
    onSelectElevenLabsAgent: (ElevenLabsAgentSummary) -> Unit = {},
    onStartRecording: () -> Unit = {},
    onStopRecordingAndTranscribe: (Boolean) -> Unit = {},
    onCancelRecording: () -> Unit = {},
    onTranscribeAudioUri: (Uri, Boolean) -> Unit = { _, _ -> },
    onClearTranscript: () -> Unit = {},
    onSendAgentMessage: (String) -> Unit = {},
    onSpeakText: (String) -> Unit = {},
    onStopSpeaking: () -> Unit = {}
) {
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current

    var currentMessage by remember { mutableStateOf(AiAssistantTracker.getRandomUpliftingMessage()) }
    var promptInput by remember { mutableStateOf("") }
    var micPermissionError by remember { mutableStateOf<String?>(null) }

    val todayKey = remember { LocalDate.now().toString() }
    val totalHabits = uiState.allHabits.size
    val completedToday = uiState.allHabits.count { it.lastCompletedDate == todayKey }
    val isElevenLabsReady = remember { ElevenLabsAgentService.isElevenLabsConfigured() }
    val dialogScrollState = rememberScrollState()

    LaunchedEffect(Unit) {
        onConnectElevenLabs()
    }

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micPermissionError = null
            onStartRecording()
        } else {
            micPermissionError = "Microphone permission denied. Allow mic access or pick an audio file."
        }
    }

    val pickAudioFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            onTranscribeAudioUri(uri, false)
        }
    }

    Dialog(onDismissRequest = {
        onStopSpeaking()
        onCancelRecording()
        onDismiss()
    }) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = TwilightSurface,
            border = BorderStroke(1.5.dp, GlowSky.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_assistant_quick_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(dialogScrollState)
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF010308),
                            border = BorderStroke(1.dp, GlowSky.copy(alpha = 0.6f)),
                            modifier = Modifier.size(40.dp)
                        ) {
                            BlueParticleWaveIcon(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Mike AI Assistant",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextWhite
                            )
                            Text(
                                text = "$completedToday/$totalHabits tasks done today",
                                fontSize = 11.sp,
                                color = NeonEmerald
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            onStopSpeaking()
                            onCancelRecording()
                            onDismiss()
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Mike AI Assistant",
                            tint = TextMutedLavender
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Gemini AI (Firebase AI Logic) Active Status Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = GlowSky.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, GlowSky.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_agent_status_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = GlowSky,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (uiState.isMikeResponding) {
                                    "Mike • Streaming Gemini AI..."
                                } else {
                                    "Mike • Powered by Gemini AI"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = GlowSky,
                                maxLines = 1
                            )
                        }
                    }

                    if (isElevenLabsReady) {
                        Spacer(modifier = Modifier.width(6.dp))

                        IconButton(
                            onClick = onConnectElevenLabs,
                            enabled = !uiState.isConnectingElevenLabs,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("ai_reconnect_elevenlabs_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh Voice Profiles",
                                tint = GlowSky,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Multi-agent selector when multiple ElevenLabs ConvAI agents are available
                if (uiState.elevenLabsAgents.size > 1) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        uiState.elevenLabsAgents.forEach { agent ->
                            val isSelected = uiState.selectedElevenLabsAgentId == agent.agentId
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSelectElevenLabsAgent(agent) },
                                label = {
                                    Text(
                                        text = agent.name?.ifBlank { null } ?: agent.agentId.take(10),
                                        fontSize = 11.sp
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GlowSky.copy(alpha = 0.25f),
                                    selectedLabelColor = GlowSky,
                                    containerColor = TwilightSurfaceElevated,
                                    labelColor = TextMutedLavender
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Coach Quote Card + Voice Playback Trigger
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = TwilightSurfaceElevated,
                    border = BorderStroke(1.dp, TwilightBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = currentMessage.title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = LilacLight
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = currentMessage.message,
                            fontSize = 13.sp,
                            color = TextWhite,
                            lineHeight = 19.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (uiState.isMikeSpeaking) {
                                        onStopSpeaking()
                                    } else {
                                        val latestAgentReply = uiState.mikeMessages
                                            .lastOrNull { !it.isUser }
                                            ?.text
                                        onSpeakText(latestAgentReply ?: currentMessage.message)
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, GlowSky.copy(alpha = 0.5f)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("ai_speak_voice_btn")
                            ) {
                                Icon(
                                    imageVector = if (uiState.isMikeSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = if (uiState.isMikeSpeaking) "Stop voice" else "Speak reply aloud",
                                    tint = GlowSky,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (uiState.isMikeSpeaking) "Stop Voice" else "Speak Voice",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = GlowSky
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // ElevenLabs Audio-to-Text Transcription Section (Mic Record + Audio File Picker)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF0A0F1F),
                    border = BorderStroke(
                        1.dp,
                        if (uiState.isRecordingAudio) CoralWarning.copy(alpha = 0.7f) else GlowSky.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_audio_transcription_section")
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "ElevenLabs Audio-to-Text (Scribe)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = GlowSky
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (uiState.isRecordingAudio) {
                                        onStopRecordingAndTranscribe(false)
                                    } else {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            micPermissionError = null
                                            onStartRecording()
                                        } else {
                                            recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                },
                                enabled = !uiState.isTranscribingAudio,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (uiState.isRecordingAudio) CoralWarning else GlowSky.copy(alpha = 0.2f),
                                    contentColor = if (uiState.isRecordingAudio) TextWhite else GlowSky
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("ai_record_audio_btn")
                            ) {
                                Icon(
                                    imageVector = if (uiState.isRecordingAudio) Icons.Default.Stop else Icons.Default.Mic,
                                    contentDescription = if (uiState.isRecordingAudio) "Stop recording and transcribe" else "Record audio to transcribe",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (uiState.isRecordingAudio) "Stop & Transcribe" else "Record Mic",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            OutlinedButton(
                                onClick = { pickAudioFileLauncher.launch("audio/*") },
                                enabled = !uiState.isRecordingAudio && !uiState.isTranscribingAudio,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, TwilightBorder),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("ai_upload_audio_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AudioFile,
                                    contentDescription = "Select audio file to transcribe",
                                    tint = LilacLight,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Audio File",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextWhite
                                )
                            }
                        }

                        if (micPermissionError != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = micPermissionError.orEmpty(),
                                fontSize = 11.sp,
                                color = CoralWarning
                            )
                        }

                        if (uiState.isTranscribingAudio) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = GlowSky
                                )
                                Text(
                                    text = "Transcribing audio with ElevenLabs Scribe...",
                                    fontSize = 11.sp,
                                    color = GlowSky
                                )
                            }
                        }

                        val transcript = uiState.transcribedAudioText
                        if (!transcript.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = TwilightSurfaceElevated,
                                border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ai_transcript_result_card")
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = buildString {
                                                append("Transcript")
                                                uiState.transcribedLanguage?.let { append(" • ${it.uppercase()}") }
                                                uiState.transcribedFileName?.let { append(" • $it") }
                                            },
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = NeonEmerald
                                        )
                                        TextButton(
                                            onClick = onClearTranscript,
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                        ) {
                                            Text("Clear", fontSize = 10.sp, color = TextMutedLavender)
                                        }
                                    }

                                    Text(
                                        text = transcript,
                                        fontSize = 12.sp,
                                        color = TextWhite,
                                        lineHeight = 17.sp
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Button(
                                            onClick = { onSendAgentMessage(transcript) },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = GlowSky,
                                                contentColor = Color(0xFF040814)
                                            ),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .minimumInteractiveComponentSize()
                                                .testTag("ai_send_transcript_btn")
                                        ) {
                                            Text(
                                                text = "Ask Mike",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = { promptInput = transcript },
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, TwilightBorder),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Text("Edit", fontSize = 11.sp, color = TextWhite)
                                        }

                                        IconButton(
                                            onClick = { clipboardManager.setText(AnnotatedString(transcript)) },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("ai_copy_transcript_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ContentCopy,
                                                contentDescription = "Copy transcribed text",
                                                tint = LilacLight,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Mike Gemini Conversation Thread
                if (uiState.mikeMessages.isNotEmpty() || uiState.isMikeResponding) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF0A0F1F),
                        border = BorderStroke(1.dp, TwilightBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp, max = 180.dp)
                    ) {
                        val chatScroll = rememberScrollState()
                        Column(
                            modifier = Modifier
                                .verticalScroll(chatScroll)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            uiState.mikeMessages.forEach { msg ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (msg.isUser) LilacAccent.copy(alpha = 0.25f) else TwilightSurfaceElevated,
                                    border = BorderStroke(
                                        1.dp,
                                        if (msg.isUser) LilacPrimary.copy(alpha = 0.45f) else TwilightBorder
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = if (msg.isUser) "You" else (msg.sourceLabel ?: "Mike AI"),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (msg.isUser) LilacLight else GlowSky
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = msg.text,
                                            fontSize = 12.sp,
                                            color = TextWhite,
                                            lineHeight = 17.sp
                                        )
                                    }
                                }
                            }
                            if (uiState.isMikeResponding && uiState.mikeMessages.lastOrNull()?.isUser != false) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = GlowSky
                                    )
                                    Text(
                                        text = "Mike is thinking...",
                                        fontSize = 11.sp,
                                        color = GlowSky
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                if (!uiState.mikeError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CoralWarning.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, CoralWarning.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_error_banner")
                    ) {
                        Text(
                            text = uiState.mikeError,
                            fontSize = 11.sp,
                            color = CoralWarning,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Quick prompt suggestions for 1-tap Gemini coaching with Mike
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val quickPrompts = listOf(
                        "Plan my Work Tasks",
                        "Help with urges",
                        "Motivate me today"
                    )
                    quickPrompts.forEach { quick ->
                        AssistChip(
                            onClick = { onSendAgentMessage(quick) },
                            label = {
                                Text(text = quick, fontSize = 11.sp, color = TextWhite)
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = TwilightSurfaceElevated
                            ),
                            border = BorderStroke(1.dp, TwilightBorder)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Message Input Row to talk with Mike (Gemini AI)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = promptInput,
                        onValueChange = { promptInput = it },
                        placeholder = {
                            Text(
                                text = "Ask Mike AI Coach...",
                                fontSize = 12.sp,
                                color = TextMutedLavender
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                val text = promptInput.trim()
                                if (text.isNotEmpty() && !uiState.isMikeResponding) {
                                    promptInput = ""
                                    onSendAgentMessage(text)
                                }
                            }
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GlowSky,
                            unfocusedBorderColor = TwilightBorder,
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            cursorColor = GlowSky
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_chat_input")
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (promptInput.isNotBlank() && !uiState.isMikeResponding) GlowSky else TwilightSurfaceElevated
                    ) {
                        IconButton(
                            onClick = {
                                val text = promptInput.trim()
                                if (text.isNotEmpty() && !uiState.isMikeResponding) {
                                    promptInput = ""
                                    onSendAgentMessage(text)
                                }
                            },
                            enabled = promptInput.isNotBlank() && !uiState.isMikeResponding,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("ai_chat_send_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send message to Mike Gemini AI",
                                tint = if (promptInput.isNotBlank() && !uiState.isMikeResponding) Color(0xFF040814) else TextMutedLavender
                            )
                        }
                    }
                }

                if (!uiState.mikeStatusNote.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = uiState.mikeStatusNote,
                        fontSize = 10.sp,
                        color = TextMutedLavender
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        currentMessage = AiAssistantTracker.sendUpliftingNotification(context)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LilacAccent,
                        contentColor = TextWhite
                    ),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("ai_dialog_boost_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Get Uplifting Coach Boost",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onStopSpeaking()
                            onCancelRecording()
                            onDismiss()
                            onOpenUrgeSurfer()
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, TwilightBorder),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("ai_dialog_urge_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Waves,
                            contentDescription = null,
                            tint = GlowSky,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Urge Wave", fontSize = 11.sp, color = TextWhite)
                    }

                    OutlinedButton(
                        onClick = {
                            onStopSpeaking()
                            onCancelRecording()
                            onDismiss()
                            onOpenTimerCoach()
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, TwilightBorder),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("ai_dialog_timer_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = null,
                            tint = LilacPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Focus Timer", fontSize = 11.sp, color = TextWhite)
                    }
                }
            }
        }
    }
}
