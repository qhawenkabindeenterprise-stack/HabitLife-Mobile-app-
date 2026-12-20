package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.ai.ElevenLabsAgentService
import com.example.ai.MikePendingActionPlan
import com.example.ai.MikeProposedAction
import com.example.data.local.AdhdMealPlanEntry
import com.example.data.local.MikeScheduleBlock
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
 * Mike: Personal AI Productivity, ADHD Nutrition & Digital Wellness Agent modal.
 * Supports Gemini streaming chat, live speech-to-text, ElevenLabs voice responses (r8TufvmR3IABF89eoRij),
 * interruption during playback, schedule/meal plan management, and action confirmation before applying.
 */
@Composable
fun AiAssistantQuickDialog(
    uiState: AscendUiState,
    onDismiss: () -> Unit,
    onOpenTimerCoach: () -> Unit,
    onOpenUrgeSurfer: () -> Unit,
    onToggleVoiceResponses: (Boolean) -> Unit = {},
    onStartLiveSpeech: () -> Unit = {},
    onStopLiveSpeech: () -> Unit = {},
    onStartRecording: () -> Unit = {},
    onStopRecordingAndTranscribe: (Boolean) -> Unit = {},
    onCancelRecording: () -> Unit = {},
    onTranscribeAudioUri: (Uri, Boolean) -> Unit = { _, _ -> },
    onUpdateDraftInput: (String) -> Unit = {},
    onSendAgentMessage: (String) -> Unit = {},
    onSpeakText: (String) -> Unit = {},
    onStopSpeaking: () -> Unit = {},
    onToggleProposedAction: (String) -> Unit = {},
    onUpdateProposedAction: (String, String, String, String, Int) -> Unit = { _, _, _, _, _ -> },
    onConfirmPendingPlan: () -> Unit = {},
    onDismissPendingPlan: () -> Unit = {},
    onReadScheduleAloud: () -> Unit = {},
    onReadMealPlanAloud: () -> Unit = {},
    onReadRemindersAloud: () -> Unit = {},
    onReadMotivationAloud: () -> Unit = {},
    onToggleScheduleBlock: (String) -> Unit = {},
    onDeleteScheduleBlock: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Chat & Voice, 1 = Schedule, 2 = Meal Plan
    var micPermissionError by remember { mutableStateOf<String?>(null) }
    var pendingMicAction by remember { mutableStateOf<String?>(null) } // "live" or "note"

    val todayIso = remember { LocalDate.now().toString() }
    val tomorrowIso = remember { LocalDate.now().plusDays(1).toString() }
    val dialogScrollState = rememberScrollState()
    val isVoiceReady = remember { ElevenLabsAgentService.isElevenLabsConfigured() }

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micPermissionError = null
            when (pendingMicAction) {
                "note" -> onStartRecording()
                else -> onStartLiveSpeech()
            }
        } else {
            micPermissionError = "Microphone permission denied. Allow mic access or upload an audio note."
        }
        pendingMicAction = null
    }

    val pickAudioFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            onTranscribeAudioUri(uri, false)
        }
    }

    fun launchWithMicPermission(mode: String) {
        onStopSpeaking() // Interrupt active speech immediately
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            micPermissionError = null
            if (mode == "note") onStartRecording() else onStartLiveSpeech()
        } else {
            pendingMicAction = mode
            recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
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
                    .padding(18.dp)
            ) {
                // Header: Mike Identity + Voice Toggle + Close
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
                                text = "Mike AI",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextWhite
                            )
                            Text(
                                text = "ADHD Focus, Nutrition & Wellness",
                                fontSize = 10.sp,
                                color = GlowSky
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (uiState.isMikeVoiceResponsesEnabled) {
                                NeonEmerald.copy(alpha = 0.16f)
                            } else {
                                TwilightSurfaceElevated
                            },
                            border = BorderStroke(
                                1.dp,
                                if (uiState.isMikeVoiceResponsesEnabled) NeonEmerald.copy(alpha = 0.6f) else TwilightBorder
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onToggleVoiceResponses(!uiState.isMikeVoiceResponsesEnabled) }
                                .testTag("ai_voice_toggle_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (uiState.isMikeVoiceResponsesEnabled) {
                                        Icons.AutoMirrored.Filled.VolumeUp
                                    } else {
                                        Icons.AutoMirrored.Filled.VolumeOff
                                    },
                                    contentDescription = if (uiState.isMikeVoiceResponsesEnabled) {
                                        "Deactivate Mike voice responses"
                                    } else {
                                        "Activate Mike voice responses"
                                    },
                                    tint = if (uiState.isMikeVoiceResponsesEnabled) NeonEmerald else TextMutedLavender,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (uiState.isMikeVoiceResponsesEnabled) "Voice ON" else "Muted",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (uiState.isMikeVoiceResponsesEnabled) NeonEmerald else TextMutedLavender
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
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Tabs: Chat & Voice | Schedule | ADHD Meal Plan
                val activeScheduleCount = uiState.mikeSchedules.count { !it.isCompleted }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val tabs = listOf(
                        "Chat & Voice" to "mike_tab_chat",
                        "Schedule ($activeScheduleCount)" to "mike_tab_schedule",
                        "Meal Plan" to "mike_tab_nutrition"
                    )
                    tabs.forEachIndexed { index, (label, tag) ->
                        val isSelected = selectedTab == index
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedTab = index },
                            label = {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GlowSky.copy(alpha = 0.22f),
                                selectedLabelColor = GlowSky,
                                containerColor = TwilightSurfaceElevated,
                                labelColor = TextMutedLavender
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = TwilightBorder,
                                selectedBorderColor = GlowSky.copy(alpha = 0.65f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag(tag)
                        )
                    }
                }

                // Active ElevenLabs Speaking Banner with instant Interrupt + Stop
                AnimatedVisibility(visible = uiState.isMikeSpeaking) {
                    Column {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = GlowSky.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, GlowSky.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mike_speaking_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = null,
                                        tint = GlowSky,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Mike speaking • Tap to interrupt",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = GlowSky
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OutlinedButton(
                                        onClick = { launchWithMicPermission("live") },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, GlowSky),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("mike_interrupt_speak_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Mic,
                                            contentDescription = "Interrupt Mike and speak",
                                            tint = GlowSky,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Interrupt", fontSize = 10.sp, color = GlowSky)
                                    }
                                    IconButton(
                                        onClick = onStopSpeaking,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("mike_stop_speaking_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Stop,
                                            contentDescription = "Stop Mike speech",
                                            tint = CoralWarning,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                when (selectedTab) {
                    0 -> {
                        // Read Aloud Bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AssistChip(
                                onClick = onReadScheduleAloud,
                                label = { Text("Read Schedule", fontSize = 10.sp, color = TextWhite) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.CalendarMonth,
                                        contentDescription = null,
                                        tint = GlowSky,
                                        modifier = Modifier.size(14.dp)
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(containerColor = TwilightSurfaceElevated),
                                border = BorderStroke(1.dp, TwilightBorder)
                            )
                            AssistChip(
                                onClick = onReadMealPlanAloud,
                                label = { Text("Read Meal Plan", fontSize = 10.sp, color = TextWhite) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Restaurant,
                                        contentDescription = null,
                                        tint = NeonEmerald,
                                        modifier = Modifier.size(14.dp)
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(containerColor = TwilightSurfaceElevated),
                                border = BorderStroke(1.dp, TwilightBorder)
                            )
                            AssistChip(
                                onClick = onReadRemindersAloud,
                                label = { Text("Read Reminders", fontSize = 10.sp, color = TextWhite) },
                                colors = AssistChipDefaults.assistChipColors(containerColor = TwilightSurfaceElevated),
                                border = BorderStroke(1.dp, TwilightBorder)
                            )
                            AssistChip(
                                onClick = onReadMotivationAloud,
                                label = { Text("Motivate Me", fontSize = 10.sp, color = TextWhite) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = LilacPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(containerColor = TwilightSurfaceElevated),
                                border = BorderStroke(1.dp, TwilightBorder)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Conversation Thread
                        if (uiState.mikeMessages.isEmpty() && !uiState.isMikeResponding) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = TwilightSurfaceElevated,
                                border = BorderStroke(1.dp, TwilightBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "Hey, I'm Mike — your ADHD Coach",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = LilacLight
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Tap Speak to create tomorrow's schedule, update your ADHD meal plan, add reminders, or help break overwhelm into clear steps. Important edits always ask for your confirmation first.",
                                        fontSize = 12.sp,
                                        color = TextWhite,
                                        lineHeight = 17.sp
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0xFF0A0F1F),
                                border = BorderStroke(1.dp, TwilightBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 80.dp, max = 210.dp)
                            ) {
                                val chatScroll = rememberScrollState()
                                Column(
                                    modifier = Modifier
                                        .verticalScroll(chatScroll)
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    uiState.mikeMessages.forEach { msg ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (msg.isUser) {
                                                LilacAccent.copy(alpha = 0.25f)
                                            } else {
                                                TwilightSurfaceElevated
                                            },
                                            border = BorderStroke(
                                                1.dp,
                                                if (msg.isUser) LilacPrimary.copy(alpha = 0.45f) else TwilightBorder
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = if (msg.isUser) "You" else (msg.sourceLabel ?: "Mike"),
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (msg.isUser) LilacLight else GlowSky
                                                    )
                                                    if (!msg.isUser && isVoiceReady) {
                                                        IconButton(
                                                            onClick = { onSpeakText(msg.text) },
                                                            modifier = Modifier.size(28.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                                contentDescription = "Read Mike message aloud",
                                                                tint = GlowSky,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                        }
                                                    }
                                                }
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
                        }

                        // Confirmation Card for Detected Spoken/Typed Schedule, Reminder & Meal Plan Actions
                        val pendingPlan = uiState.pendingConfirmationPlan
                        if (pendingPlan != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            MikeActionConfirmationCard(
                                plan = pendingPlan,
                                onToggleAction = onToggleProposedAction,
                                onUpdateAction = onUpdateProposedAction,
                                onConfirm = onConfirmPendingPlan,
                                onDismiss = onDismissPendingPlan
                            )
                        }

                        if (!uiState.mikeError.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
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
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Live Speech + Long Voice Note + Audio Upload Bar
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF0A0F1F),
                            border = BorderStroke(
                                1.dp,
                                if (uiState.isMikeListeningLive || uiState.isRecordingAudio) {
                                    CoralWarning.copy(alpha = 0.75f)
                                } else {
                                    GlowSky.copy(alpha = 0.35f)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_audio_transcription_section")
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            if (uiState.isMikeListeningLive) {
                                                onStopLiveSpeech()
                                            } else {
                                                launchWithMicPermission("live")
                                            }
                                        },
                                        enabled = !uiState.isRecordingAudio && !uiState.isTranscribingAudio,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (uiState.isMikeListeningLive) CoralWarning else GlowSky,
                                            contentColor = if (uiState.isMikeListeningLive) TextWhite else Color(0xFF040814)
                                        ),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .weight(1.1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("ai_live_mic_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (uiState.isMikeListeningLive) Icons.Default.Stop else Icons.Default.Mic,
                                            contentDescription = if (uiState.isMikeListeningLive) {
                                                "Stop live speech"
                                            } else {
                                                "Speak live with Mike"
                                            },
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (uiState.isMikeListeningLive) "Listening..." else "Speak Live",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            if (uiState.isRecordingAudio) {
                                                onStopRecordingAndTranscribe(false)
                                            } else {
                                                launchWithMicPermission("note")
                                            }
                                        },
                                        enabled = !uiState.isMikeListeningLive && !uiState.isTranscribingAudio,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (uiState.isRecordingAudio) CoralWarning else TwilightBorder
                                        ),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("ai_record_audio_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (uiState.isRecordingAudio) Icons.Default.Stop else Icons.Default.Mic,
                                            contentDescription = if (uiState.isRecordingAudio) {
                                                "Stop voice note recording"
                                            } else {
                                                "Record longer voice note"
                                            },
                                            tint = if (uiState.isRecordingAudio) CoralWarning else LilacLight,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (uiState.isRecordingAudio) "Stop Note" else "Long Note",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (uiState.isRecordingAudio) CoralWarning else TextWhite
                                        )
                                    }

                                    IconButton(
                                        onClick = { pickAudioFileLauncher.launch("audio/*") },
                                        enabled = !uiState.isMikeListeningLive && !uiState.isRecordingAudio && !uiState.isTranscribingAudio,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("ai_upload_audio_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AudioFile,
                                            contentDescription = "Transcribe audio file",
                                            tint = LilacLight,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                if (micPermissionError != null) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = micPermissionError.orEmpty(),
                                        fontSize = 10.sp,
                                        color = CoralWarning
                                    )
                                }

                                if (uiState.isTranscribingAudio) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(13.dp),
                                            strokeWidth = 2.dp,
                                            color = GlowSky
                                        )
                                        Text(
                                            text = "Transcribing speech to editable text...",
                                            fontSize = 10.sp,
                                            color = GlowSky
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Editable Speech Transcript / Text Message Input
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = uiState.mikeDraftInput,
                                onValueChange = onUpdateDraftInput,
                                placeholder = {
                                    Text(
                                        text = "Speak or type (editable) to Mike...",
                                        fontSize = 12.sp,
                                        color = TextMutedLavender
                                    )
                                },
                                maxLines = 4,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(
                                    onSend = {
                                        val text = uiState.mikeDraftInput.trim()
                                        if (text.isNotEmpty() && !uiState.isMikeResponding) {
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
                                color = if (uiState.mikeDraftInput.isNotBlank() && !uiState.isMikeResponding) {
                                    GlowSky
                                } else {
                                    TwilightSurfaceElevated
                                }
                            ) {
                                IconButton(
                                    onClick = {
                                        val text = uiState.mikeDraftInput.trim()
                                        if (text.isNotEmpty() && !uiState.isMikeResponding) {
                                            onSendAgentMessage(text)
                                        }
                                    },
                                    enabled = uiState.mikeDraftInput.isNotBlank() && !uiState.isMikeResponding,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("ai_chat_send_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Send instruction to Mike",
                                        tint = if (uiState.mikeDraftInput.isNotBlank() && !uiState.isMikeResponding) {
                                            Color(0xFF040814)
                                        } else {
                                            TextMutedLavender
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Quick ADHD Coach Prompt Suggestions
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val quickPrompts = listOf(
                                "Create a schedule for tomorrow: study math 2 hours, exercise 30 mins, work on business",
                                "Change my lunch meal plan to salmon and avocado salad",
                                "Remind me to hydrate every afternoon",
                                "Help me stop doomscrolling now"
                            )
                            val labels = listOf(
                                "Sample Tomorrow Schedule",
                                "ADHD Nutrition Edit",
                                "Add Reminder",
                                "Digital Self-Control"
                            )
                            quickPrompts.forEachIndexed { idx, promptText ->
                                AssistChip(
                                    onClick = { onSendAgentMessage(promptText) },
                                    label = { Text(text = labels[idx], fontSize = 10.sp, color = TextWhite) },
                                    colors = AssistChipDefaults.assistChipColors(containerColor = TwilightSurfaceElevated),
                                    border = BorderStroke(1.dp, TwilightBorder)
                                )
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
                    }

                    1 -> {
                        // Schedule Tab
                        MikeScheduleTabContent(
                            schedules = uiState.mikeSchedules,
                            todayIso = todayIso,
                            tomorrowIso = tomorrowIso,
                            onReadScheduleAloud = onReadScheduleAloud,
                            onToggleBlock = onToggleScheduleBlock,
                            onDeleteBlock = onDeleteScheduleBlock,
                            onPlanWithVoice = {
                                selectedTab = 0
                                launchWithMicPermission("live")
                            }
                        )
                    }

                    2 -> {
                        // ADHD Nutrition Meal Plan Tab
                        MikeMealPlanTabContent(
                            meals = uiState.mikeMealPlan,
                            onReadMealPlanAloud = onReadMealPlanAloud,
                            onAskToModifySlot = { slot ->
                                selectedTab = 0
                                onUpdateDraftInput("Change my $slot meal plan to ")
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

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

@Composable
private fun MikeActionConfirmationCard(
    plan: MikePendingActionPlan,
    onToggleAction: (String) -> Unit,
    onUpdateAction: (String, String, String, String, Int) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    var editingActionId by remember { mutableStateOf<String?>(null) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = NeonEmerald.copy(alpha = 0.08f),
        border = BorderStroke(1.4.dp, NeonEmerald.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mike_confirmation_card")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "Confirm Mike's Plan Before Saving",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = NeonEmerald
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = plan.summary,
                fontSize = 11.sp,
                color = TextWhite,
                lineHeight = 15.sp
            )
            Spacer(modifier = Modifier.height(8.dp))

            plan.actions.forEach { action ->
                ActionConfirmationItemRow(
                    action = action,
                    isEditing = editingActionId == action.id,
                    onToggleSelect = { onToggleAction(action.id) },
                    onToggleEdit = {
                        editingActionId = if (editingActionId == action.id) null else action.id
                    },
                    onSaveEdit = { title, dateIso, startTime, duration ->
                        onUpdateAction(action.id, title, dateIso, startTime, duration)
                        editingActionId = null
                    }
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onConfirm,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonEmerald,
                        contentColor = Color(0xFF04140D)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("mike_confirm_plan_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Confirm & Apply", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, TwilightBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mike_cancel_plan_btn")
                ) {
                    Text("Cancel", fontSize = 11.sp, color = TextMutedLavender)
                }
            }
        }
    }
}

@Composable
private fun ActionConfirmationItemRow(
    action: MikeProposedAction,
    isEditing: Boolean,
    onToggleSelect: () -> Unit,
    onToggleEdit: () -> Unit,
    onSaveEdit: (String, String, String, Int) -> Unit
) {
    var draftTitle by remember(action.id, action.title) { mutableStateOf(action.title) }
    var draftDate by remember(action.id, action.dateIso) { mutableStateOf(action.dateIso) }
    var draftTime by remember(action.id, action.startTime) { mutableStateOf(action.startTime) }
    var draftDuration by remember(action.id, action.durationMinutes) { mutableStateOf(action.durationMinutes.toString()) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = TwilightSurfaceElevated,
        border = BorderStroke(1.dp, TwilightBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Checkbox(
                    checked = action.isSelected,
                    onCheckedChange = { onToggleSelect() },
                    colors = CheckboxDefaults.colors(
                        checkedColor = NeonEmerald,
                        checkmarkColor = Color(0xFF04140D)
                    )
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = action.type.label,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = GlowSky
                    )
                    Text(
                        text = action.title,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextWhite
                    )
                    val meta = buildString {
                        if (action.dateIso.isNotBlank()) append(action.dateIso)
                        if (action.startTime.isNotBlank()) {
                            if (isNotEmpty()) append(" • ")
                            append(action.startTime)
                        }
                        if (action.durationMinutes > 0 && action.type.name.contains("SCHEDULE")) {
                            if (isNotEmpty()) append(" • ")
                            append("${action.durationMinutes} min")
                        }
                        if (action.mealSlot.isNotBlank()) {
                            if (isNotEmpty()) append(" • ")
                            append(action.mealSlot)
                        }
                    }
                    if (meta.isNotBlank()) {
                        Text(text = meta, fontSize = 10.sp, color = TextMutedLavender)
                    }
                }
                IconButton(
                    onClick = onToggleEdit,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit proposed item",
                        tint = LilacLight,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (isEditing) {
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = draftTitle,
                    onValueChange = { draftTitle = it },
                    label = { Text("Title", fontSize = 10.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = draftDate,
                        onValueChange = { draftDate = it },
                        label = { Text("Date", fontSize = 10.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = draftTime,
                        onValueChange = { draftTime = it },
                        label = { Text("Time", fontSize = 10.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                    OutlinedTextField(
                        value = draftDuration,
                        onValueChange = { draftDuration = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Mins", fontSize = 10.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(0.6f)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = {
                        onSaveEdit(
                            draftTitle.trim().ifBlank { action.title },
                            draftDate.trim().ifBlank { action.dateIso },
                            draftTime.trim().ifBlank { action.startTime },
                            draftDuration.toIntOrNull() ?: action.durationMinutes
                        )
                    }) {
                        Text("Save Edit", color = NeonEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun MikeScheduleTabContent(
    schedules: List<MikeScheduleBlock>,
    todayIso: String,
    tomorrowIso: String,
    onReadScheduleAloud: () -> Unit,
    onToggleBlock: (String) -> Unit,
    onDeleteBlock: (String) -> Unit,
    onPlanWithVoice: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ADHD Time-Blocked Schedule",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = TextWhite
            )
            OutlinedButton(
                onClick = onReadScheduleAloud,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, GlowSky.copy(alpha = 0.6f)),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = null,
                    tint = GlowSky,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Read Aloud", fontSize = 10.sp, color = GlowSky)
            }
        }

        if (schedules.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = TwilightSurfaceElevated,
                border = BorderStroke(1.dp, TwilightBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "No schedule blocks yet",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextWhite
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Say: \"Mike, create a schedule for tomorrow. Study mathematics for two hours, exercise for 30 minutes and work on my business.\"",
                        fontSize = 11.sp,
                        color = TextMutedLavender,
                        lineHeight = 16.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onPlanWithVoice,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GlowSky,
                            contentColor = Color(0xFF040814)
                        ),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(imageVector = Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Speak Schedule to Mike", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                schedules.forEach { block ->
                    val dateLabel = when (block.dateIso) {
                        todayIso -> "Today"
                        tomorrowIso -> "Tomorrow"
                        else -> block.dateIso
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = TwilightSurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (block.isCompleted) NeonEmerald.copy(alpha = 0.4f) else TwilightBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = block.isCompleted,
                                onCheckedChange = { onToggleBlock(block.id) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = NeonEmerald,
                                    checkmarkColor = Color(0xFF04140D)
                                )
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = block.title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (block.isCompleted) TextMutedLavender else TextWhite,
                                    textDecoration = if (block.isCompleted) TextDecoration.LineThrough else null
                                )
                                Text(
                                    text = "$dateLabel • ${block.startTime} • ${block.durationMinutes} min • ${block.category}",
                                    fontSize = 10.sp,
                                    color = GlowSky
                                )
                            }
                            IconButton(
                                onClick = { onDeleteBlock(block.id) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete schedule block",
                                    tint = CoralWarning,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MikeMealPlanTabContent(
    meals: List<AdhdMealPlanEntry>,
    onReadMealPlanAloud: () -> Unit,
    onAskToModifySlot: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ADHD Brain Nutrition Plan",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = TextWhite
            )
            OutlinedButton(
                onClick = onReadMealPlanAloud,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.6f)),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = null,
                    tint = NeonEmerald,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Read Plan", fontSize = 10.sp, color = NeonEmerald)
            }
        }

        meals.forEach { meal ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = TwilightSurfaceElevated,
                border = BorderStroke(1.dp, TwilightBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${meal.mealSlot} • ${meal.suggestedTime}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonEmerald
                        )
                        TextButton(
                            onClick = { onAskToModifySlot(meal.mealSlot) },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                        ) {
                            Text("Edit with Mike", fontSize = 10.sp, color = GlowSky)
                        }
                    }
                    Text(
                        text = meal.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextWhite
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = meal.nutritionNote,
                        fontSize = 11.sp,
                        color = TextMutedLavender,
                        lineHeight = 15.sp
                    )
                }
            }
        }
    }
}
