package com.voiceos.app.features.home

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.voiceos.app.VoiceOSUiState
import com.voiceos.app.core.device.ContactActionKind
import com.voiceos.app.core.speech.WakeWordStatus
import com.voiceos.app.ui.theme.CyanAccent
import com.voiceos.app.ui.theme.CyanGlow
import com.voiceos.app.ui.theme.ElectricBlue
import com.voiceos.app.ui.theme.ErrorRose
import com.voiceos.app.ui.theme.NavyBackground
import com.voiceos.app.ui.theme.NavyBorder
import com.voiceos.app.ui.theme.NavySurface
import com.voiceos.app.ui.theme.NavySurfaceVariant
import com.voiceos.app.ui.theme.SuccessGreen
import com.voiceos.app.ui.theme.TextPrimary
import com.voiceos.app.ui.theme.TextSecondary
import com.voiceos.app.ui.theme.VoiceOSTheme
import com.voiceos.app.ui.theme.WarningAmber
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class MicState(val label: String) {
    IDLE("Idle"),
    LISTENING("Listening"),
    PROCESSING("Processing"),
    EXECUTING("Executing"),
    SUCCESS("Success"),
    ERROR("Error")
}

@Composable
fun HomeScreen(
    uiState: VoiceOSUiState,
    onMicPermissionResult: (Boolean) -> Unit,
    onContactsPermissionResult: (Boolean) -> Unit,
    onCallPhonePermissionResult: (Boolean) -> Unit,
    onToggleListening: () -> Unit,
    onConfirmContactAction: (String?) -> Unit,
    onDismissContactAction: () -> Unit,
    onUndoClick: () -> Unit = {},
    onQuickCommandClick: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onMicPermissionResult(granted)
    }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onContactsPermissionResult(granted)
    }

    LaunchedEffect(uiState.shouldRequestContactsPermission) {
        if (uiState.shouldRequestContactsPermission) {
            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    val context = LocalContext.current
    var pendingCallPhoneAfterPermission by remember { mutableStateOf<String?>(null) }
    val callPhonePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        val phone = pendingCallPhoneAfterPermission
        pendingCallPhoneAfterPermission = null
        onConfirmContactAction(phone)
    }

    fun triggerContactConfirmation(selectedPhone: String?, isCallAction: Boolean) {
        if (isCallAction && !selectedPhone.isNullOrBlank() &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingCallPhoneAfterPermission = selectedPhone
            callPhonePermissionLauncher.launch(Manifest.permission.CALL_PHONE)
        } else {
            onConfirmContactAction(selectedPhone)
        }
    }

    val obsidianBg = Color(0xFF06090F)
    val stateColor by animateColorAsState(
        targetValue = when (uiState.micState) {
            MicState.IDLE -> CyanGlow
            MicState.LISTENING -> CyanGlow
            MicState.PROCESSING -> ElectricBlue
            MicState.EXECUTING -> WarningAmber
            MicState.SUCCESS -> SuccessGreen
            MicState.ERROR -> ErrorRose
        },
        label = "stateColor"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(obsidianBg)
            .padding(horizontal = 24.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Centered Frosted-Glass Pill
        Surface(
            shape = CircleShape,
            color = Color(0xCC111827),
            border = BorderStroke(1.dp, Color(0x3367E8F9))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(
                            if (uiState.wakeWordStatus == WakeWordStatus.ACTIVE) SuccessGreen else CyanGlow
                        )
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (uiState.wakeWordStatus == WakeWordStatus.ACTIVE) {
                        "VoiceOS  •  \"${uiState.wakeWordPhrase}\""
                    } else {
                        "VoiceOS  •  ${uiState.wakeWordPhrase}"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Point 3: Subtle live sub-status hint under the top pill (fades out when showing result)
        val showSubStatus = uiState.micState == MicState.IDLE ||
            uiState.micState == MicState.LISTENING ||
            uiState.micState == MicState.PROCESSING
        AnimatedVisibility(
            visible = showSubStatus,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(220))
        ) {
            val hintText = when (uiState.micState) {
                MicState.LISTENING -> "Listening… speak your command"
                MicState.PROCESSING -> "Understanding command…"
                else -> if (uiState.wakeWordStatus == WakeWordStatus.ACTIVE) {
                    "Tap mic or say \"${uiState.wakeWordPhrase}\""
                } else {
                    "Tap the equalizer mic to speak"
                }
            }
            Text(
                text = hintText,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        // Centered Minimalist Stage: Sweeping Aurora + Geometric Mic + Borderless Transcript
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AuroraGeometricMic(
                state = uiState.micState,
                rmsLevel = uiState.rmsLevel,
                onClick = {
                    if (uiState.hasMicPermission) {
                        onToggleListening()
                    } else {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (uiState.micState == MicState.LISTENING) {
                AudioWaveformRow(rmsLevel = uiState.rmsLevel)
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Minimal status label
            Text(
                text = if (uiState.micState == MicState.LISTENING) "TAP TO STOP" else uiState.micState.label.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = stateColor.copy(alpha = 0.85f)
            )

            Spacer(modifier = Modifier.height(26.dp))

            // Borderless centered transcript & response (Minimal Glassmorphic Orbit style)
            Text(
                text = "\"${uiState.recognizedText}\"",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = uiState.assistantResponse,
                style = MaterialTheme.typography.bodyLarge,
                color = CyanGlow.copy(alpha = 0.90f),
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Point 5: Floating Undo pill for reversible actions
        AnimatedVisibility(
            visible = uiState.canUndo && uiState.undoLabel != null,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(200))
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xCC111827),
                border = BorderStroke(1.dp, Color(0x5567E8F9)),
                modifier = Modifier
                    .padding(bottom = 10.dp)
                    .clickable { onUndoClick() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Undo",
                        tint = CyanGlow,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Undo • ${uiState.undoLabel.orEmpty()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Point 7: Optional Quick Command Chips (togglable in Settings)
        AnimatedVisibility(
            visible = uiState.showQuickCommandChips,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(200))
        ) {
            val quickChips = listOf(
                if (uiState.isFlashlightOn) "Flashlight off" else "Flashlight on",
                "Open YouTube",
                "Take screenshot"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                quickChips.forEach { cmd ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0x990F172A),
                        border = BorderStroke(1.dp, Color(0x2E67E8F9)),
                        modifier = Modifier.clickable { onQuickCommandClick(cmd) }
                    ) {
                        Text(
                            text = cmd,
                            style = MaterialTheme.typography.labelMedium,
                            color = CyanGlow,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }

    uiState.pendingContactConfirmation?.let { pending ->
        AlertDialog(
            onDismissRequest = onDismissContactAction,
            containerColor = NavySurface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text(pending.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(pending.message)
                    if (pending.matches.size > 1) {
                        pending.matches.forEach { match ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = NavySurfaceVariant,
                                border = BorderStroke(1.dp, NavyBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        triggerContactConfirmation(
                                            match.phoneNumber,
                                            pending.actionKind == ContactActionKind.CALL
                                        )
                                    }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = match.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = match.phoneNumber,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = CyanAccent
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (pending.matches.size <= 1) {
                    Button(
                        onClick = {
                            triggerContactConfirmation(
                                pending.matches.firstOrNull()?.phoneNumber,
                                pending.actionKind == ContactActionKind.CALL
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyanAccent,
                            contentColor = NavyBackground
                        )
                    ) {
                        Text(
                            if (pending.actionKind == ContactActionKind.CALL) {
                                "Call Now"
                            } else {
                                "Continue"
                            }
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissContactAction) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun AuroraGeometricMic(
    state: MicState,
    rmsLevel: Float,
    onClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "minimalOrbit")
    val isActive = state == MicState.LISTENING || state == MicState.PROCESSING || state == MicState.EXECUTING

    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isActive) 2800 else 6400,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    val driftPhase by infiniteTransition.animateFloat(
        initialValue = (2.0 * PI).toFloat(),
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isActive) 4200 else 8600,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "driftPhase"
    )

    val micFloat by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isActive) 1.09f else 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 500 else 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "micFloat"
    )

    val audioBoost by animateFloatAsState(
        targetValue = if (state == MicState.LISTENING) (0.30f + rmsLevel * 0.70f) else if (isActive) 0.35f else 0.12f,
        animationSpec = tween(durationMillis = 120),
        label = "audioBoost"
    )

    val iceWhite = Color(0xFFE0F7FA)
    val glacialCyan = when (state) {
        MicState.ERROR -> ErrorRose
        MicState.SUCCESS -> SuccessGreen
        else -> Color(0xFF67E8F9)
    }
    val skyBlue = when (state) {
        MicState.ERROR -> ErrorRose
        MicState.SUCCESS -> CyanAccent
        else -> Color(0xFF38BDF8)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clickable(onClick = onClick)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f

            // Ambient radial glow behind geometric mic
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glacialCyan.copy(alpha = if (isActive) 0.30f else 0.16f),
                        skyBlue.copy(alpha = 0.05f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = h * 0.56f
                ),
                radius = h * 0.56f,
                center = Offset(cx, cy)
            )

            // 3 flowing horizontal Arctic Ice-Blue Aurora silk waves across width
            val waveConfigs = listOf(
                Triple(0f, 1.0f, 18.dp.toPx()),
                Triple(1.5f, 0.75f, 13.dp.toPx()),
                Triple(3.1f, 1.2f, 9.dp.toPx())
            )
            waveConfigs.forEach { (offset, ampMul, strokeW) ->
                val wavePath = buildHorizontalAuroraWave(
                    width = w,
                    centerY = cy,
                    amplitude = (24.dp.toPx() + audioBoost * 26.dp.toPx()) * ampMul,
                    phase1 = wavePhase + offset,
                    phase2 = driftPhase + offset * 0.6f
                )
                drawPath(
                    path = wavePath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            glacialCyan.copy(alpha = if (isActive) 0.36f else 0.22f),
                            iceWhite.copy(alpha = if (isActive) 0.44f else 0.26f),
                            skyBlue.copy(alpha = if (isActive) 0.34f else 0.20f),
                            Color.Transparent
                        )
                    ),
                    style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = wavePath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            iceWhite.copy(alpha = if (isActive) 0.85f else 0.58f),
                            glacialCyan.copy(alpha = 0.70f),
                            iceWhite.copy(alpha = if (isActive) 0.85f else 0.58f),
                            Color.Transparent
                        )
                    ),
                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // Option A: 5-Bar Diamond Soundwave Equalizer Mic (centered)
            val s = micFloat
            val barWidth = 10.dp.toPx() * s
            val barGap = 10.dp.toPx() * s
            val totalWidth = barWidth * 5f + barGap * 4f
            val startX = cx - totalWidth / 2f
            val maxBarH = 92.dp.toPx() * s
            val baseRatios = listOf(0.36f, 0.68f, 1.0f, 0.68f, 0.36f)

            baseRatios.forEachIndexed { idx, baseRatio ->
                val pulse = sin(wavePhase * 2f + idx * 0.9f) * (0.08f + audioBoost * 0.22f)
                val ratio = (baseRatio + pulse).coerceIn(0.24f, 1.15f)
                val barH = maxBarH * ratio
                val x = startX + idx * (barWidth + barGap)
                val y = cy - barH / 2f

                // Soft outer glacial cyan glow halo
                drawRoundRect(
                    color = glacialCyan.copy(alpha = 0.28f + audioBoost * 0.22f),
                    topLeft = Offset(x - 3.dp.toPx(), y - 3.dp.toPx()),
                    size = Size(barWidth + 6.dp.toPx(), barH + 6.dp.toPx()),
                    cornerRadius = CornerRadius((barWidth + 6.dp.toPx()) / 2f, (barWidth + 6.dp.toPx()) / 2f)
                )

                // Crisp white-to-glacial-cyan glowing equalizer pill
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White, iceWhite, glacialCyan, skyBlue),
                        startY = y,
                        endY = y + barH
                    ),
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barH),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
            }
        }
    }
}

private fun buildHorizontalAuroraWave(
    width: Float,
    centerY: Float,
    amplitude: Float,
    phase1: Float,
    phase2: Float
): Path {
    val steps = 44
    val path = Path()
    for (i in 0..steps) {
        val t = i.toFloat() / steps
        val x = t * width
        // Taper amplitude at edges so waves frame the center cleanly
        val envelope = sin(PI * t).toFloat()
        val y = centerY + amplitude * envelope * (
            sin(2.5f * PI.toFloat() * t + phase1) * 0.65f +
                cos(4.0f * PI.toFloat() * t - phase2) * 0.35f
            )
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    return path
}

@Composable
private fun AudioWaveformRow(rmsLevel: Float) {
    val multipliers = listOf(0.45f, 0.75f, 1.0f, 0.85f, 0.6f, 0.9f, 0.5f)
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(24.dp)
    ) {
        multipliers.forEach { m ->
            val barHeight by animateFloatAsState(
                targetValue = (6f + (18f * rmsLevel * m)).coerceIn(6f, 24f),
                animationSpec = tween(durationMillis = 90),
                label = "waveBar"
            )
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(barHeight.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(CyanGlow)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    VoiceOSTheme {
        HomeScreen(
            uiState = VoiceOSUiState(),
            onMicPermissionResult = {},
            onContactsPermissionResult = {},
            onCallPhonePermissionResult = {},
            onToggleListening = {},
            onConfirmContactAction = {},
            onDismissContactAction = {}
        )
    }
}
