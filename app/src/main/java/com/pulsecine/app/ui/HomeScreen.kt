package com.pulsecine.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulsecine.app.R
import com.pulsecine.app.dsp.HapticMode
import com.pulsecine.app.dsp.HapticSettings
import com.pulsecine.app.haptics.HapticCapability
import com.pulsecine.app.haptics.HapticTier
import com.pulsecine.app.haptics.SidecarAhapTrack
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    capability: HapticCapability,
    settings: HapticSettings,
    loadedAhap: SidecarAhapTrack?,
    ahapError: String?,
    onSettingsChange: (HapticSettings) -> Unit,
    onPickVideo: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onPickAhap: () -> Unit,
    onClearAhap: () -> Unit,
    onDemoF1: () -> Unit,
    onDemoExplosion: () -> Unit,
    onDemoPitStop: () -> Unit,
    onDemoHeartbeat: () -> Unit
) {
    var showUrlDialog by remember { mutableStateOf(false) }
    var streamUrlText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF151820), PulseColors.Background, Color(0xFF090B0E))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header with generated app icon
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.mipmap.ic_launcher),
                contentDescription = "PulseCine icon",
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "PulseCine",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp,
                    color = PulseColors.TextPrimary
                )
                Text(
                    text = "Feel every engine roar, crash & beat",
                    fontSize = 13.sp,
                    color = PulseColors.TextSecondary
                )
            }
            Surface(
                shape = CircleShape,
                color = if (settings.enabled) PulseColors.Primary.copy(alpha = 0.18f) else PulseColors.SurfaceElevated,
                border = BorderStroke(
                    1.dp,
                    if (settings.enabled) PulseColors.Primary else PulseColors.Outline
                ),
                modifier = Modifier.clickable {
                    onSettingsChange(settings.copy(enabled = !settings.enabled))
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Vibration,
                        contentDescription = null,
                        tint = if (settings.enabled) PulseColors.Primary else PulseColors.TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (settings.enabled) "ON" else "OFF",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (settings.enabled) PulseColors.Primary else PulseColors.TextSecondary
                    )
                }
            }
        }

        // Primary Action Card: Open Video
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = PulseColors.Surface,
            border = BorderStroke(1.dp, PulseColors.Primary.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                PulseColors.Primary.copy(alpha = 0.16f),
                                PulseColors.Secondary.copy(alpha = 0.08f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(PulseColors.Primary, PulseColors.Secondary)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Watch Video with Haptics",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = PulseColors.TextPrimary
                            )
                            Text(
                                text = "MP4, MKV, MOV, WEBM or direct HLS/MP4 URL",
                                fontSize = 12.sp,
                                color = PulseColors.TextSecondary
                            )
                        }
                    }

                    Button(
                        onClick = onPickVideo,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PulseColors.Primary,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Pick Video from Device",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showUrlDialog = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, PulseColors.Outline)
                        ) {
                            Icon(
                                Icons.Rounded.Link,
                                contentDescription = null,
                                tint = PulseColors.TextPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Stream URL",
                                color = PulseColors.TextPrimary,
                                fontSize = 13.sp
                            )
                        }
                        OutlinedButton(
                            onClick = onPickAhap,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (loadedAhap != null) PulseColors.Secondary else PulseColors.Outline
                            )
                        ) {
                            Icon(
                                Icons.Rounded.Subtitles,
                                contentDescription = null,
                                tint = if (loadedAhap != null) PulseColors.Secondary else PulseColors.TextPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (loadedAhap != null) "AHAP Loaded" else "Load .AHAP",
                                color = if (loadedAhap != null) PulseColors.Secondary else PulseColors.TextPrimary,
                                fontSize = 13.sp
                            )
                        }
                    }

                    if (loadedAhap != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = PulseColors.Secondary.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, PulseColors.Secondary.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = PulseColors.Secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${loadedAhap.name} · ${loadedAhap.events.size} haptic cues",
                                    fontSize = 12.sp,
                                    color = PulseColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = onClearAhap,
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Remove AHAP",
                                        tint = PulseColors.TextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (!ahapError.isNullOrBlank()) {
                        Text(
                            text = ahapError,
                            fontSize = 12.sp,
                            color = PulseColors.Primary
                        )
                    }
                }
            }
        }

        // Instant Haptic Demos
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Test Your Motor Right Now",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = PulseColors.TextPrimary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DemoChip("F1 Rev", Icons.Rounded.Speed, PulseColors.Primary, onDemoF1, Modifier.weight(1f))
                DemoChip("Explosion", Icons.Rounded.Bolt, PulseColors.Secondary, onDemoExplosion, Modifier.weight(1f))
                DemoChip("Pit Stop", Icons.Rounded.GraphicEq, Color(0xFFFF6B35), onDemoPitStop, Modifier.weight(1f))
                DemoChip("Heartbeat", Icons.Rounded.Favorite, Color(0xFFFF4F8B), onDemoHeartbeat, Modifier.weight(1f))
            }
        }

        // Haptic Tuning Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = PulseColors.Surface,
            border = BorderStroke(1.dp, PulseColors.Outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Haptic Profile",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PulseColors.TextPrimary
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HapticMode.entries.forEach { mode ->
                        val selected = settings.mode == mode
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) PulseColors.Primary.copy(alpha = 0.2f) else PulseColors.SurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (selected) PulseColors.Primary else PulseColors.Outline
                            ),
                            modifier = Modifier.clickable {
                                onSettingsChange(
                                    settings.copy(
                                        mode = mode,
                                        speechSuppression = mode.defaultSpeechSuppression
                                    )
                                )
                            }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                                Text(
                                    text = mode.displayName,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) PulseColors.Primary else PulseColors.TextPrimary
                                )
                                Text(
                                    text = mode.subtitle,
                                    fontSize = 10.sp,
                                    color = PulseColors.TextSecondary
                                )
                            }
                        }
                    }
                }

                // Intensity Slider
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Intensity", fontSize = 13.sp, color = PulseColors.TextPrimary)
                        Text(
                            "${(settings.intensity * 100).roundToInt()}%",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = PulseColors.Secondary
                        )
                    }
                    Slider(
                        value = settings.intensity,
                        onValueChange = { onSettingsChange(settings.copy(intensity = it)) },
                        valueRange = 0.2f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = PulseColors.Primary,
                            activeTrackColor = PulseColors.Primary,
                            inactiveTrackColor = PulseColors.SurfaceElevated
                        )
                    )
                }

                // Bluetooth Latency Compensation Slider
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Bluetooth Audio Delay", fontSize = 13.sp, color = PulseColors.TextPrimary)
                        Text(
                            if (settings.bluetoothDelayMs == 0) "0 ms (Speakers)" else "+${settings.bluetoothDelayMs} ms",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = PulseColors.Info
                        )
                    }
                    Slider(
                        value = settings.bluetoothDelayMs.toFloat(),
                        onValueChange = { onSettingsChange(settings.copy(bluetoothDelayMs = (it / 10f).roundToInt() * 10)) },
                        valueRange = 0f..400f,
                        colors = SliderDefaults.colors(
                            thumbColor = PulseColors.Info,
                            activeTrackColor = PulseColors.Info,
                            inactiveTrackColor = PulseColors.SurfaceElevated
                        )
                    )
                }

                // Toggles
                SettingSwitchRow(
                    title = "Dialogue Suppression",
                    subtitle = "Keeps talking scenes calm so crashes & engines hit harder",
                    checked = settings.speechSuppression,
                    onCheckedChange = { onSettingsChange(settings.copy(speechSuppression = it)) }
                )

                SettingSwitchRow(
                    title = "Table-Mode Auto-Mute",
                    subtitle = "Pauses vibration when phone lies flat & still on a desk",
                    checked = settings.tableAutoMute,
                    onCheckedChange = { onSettingsChange(settings.copy(tableAutoMute = it)) }
                )
            }
        }

        // Hardware Capability Diagnostics Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = PulseColors.Surface,
            border = BorderStroke(1.dp, PulseColors.Outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Memory,
                        contentDescription = null,
                        tint = PulseColors.Secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = capability.deviceModel,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PulseColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = capability.androidVersionLabel,
                        fontSize = 11.sp,
                        color = PulseColors.TextSecondary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = when (capability.tier) {
                        HapticTier.PWLE_ENVELOPE -> PulseColors.Success.copy(alpha = 0.14f)
                        HapticTier.PRIMITIVES_AND_WAVEFORM -> PulseColors.Secondary.copy(alpha = 0.15f)
                        else -> PulseColors.SurfaceElevated
                    }
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(
                            text = capability.tier.badge,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = when (capability.tier) {
                                HapticTier.PWLE_ENVELOPE -> PulseColors.Success
                                HapticTier.PRIMITIVES_AND_WAVEFORM -> PulseColors.Secondary
                                else -> PulseColors.TextPrimary
                            }
                        )
                        Text(
                            text = capability.tier.detail,
                            fontSize = 11.sp,
                            color = PulseColors.TextSecondary
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CapabilityPill("Amplitude", capability.hasAmplitudeControl)
                    CapabilityPill("Primitives (${capability.supportedPrimitiveIds.size})", capability.supportsPrimitives)
                    CapabilityPill("PWLE Env", capability.supportsEnvelopeEffects)
                }

                Text(
                    text = "Tip: On Poco / HyperOS devices, keep System Haptics enabled and Battery Saver off for full motor strength.",
                    fontSize = 11.sp,
                    color = PulseColors.TextSecondary
                )
            }
        }
    }

    if (showUrlDialog) {
        AlertDialog(
            onDismissRequest = { showUrlDialog = false },
            containerColor = PulseColors.Surface,
            title = { Text("Open Direct Video URL", color = PulseColors.TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Paste a direct MP4, MKV, or HLS (.m3u8) stream link.",
                        fontSize = 13.sp,
                        color = PulseColors.TextSecondary
                    )
                    OutlinedTextField(
                        value = streamUrlText,
                        onValueChange = { streamUrlText = it },
                        singleLine = true,
                        placeholder = { Text("https://example.com/trailer.mp4") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = streamUrlText.trim()
                        if (trimmed.isNotEmpty()) {
                            showUrlDialog = false
                            onOpenUrl(trimmed)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PulseColors.Primary)
                ) {
                    Text("Play")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUrlDialog = false }) {
                    Text("Cancel", color = PulseColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun DemoChip(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PulseColors.Surface,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = PulseColors.TextPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = PulseColors.TextPrimary)
            Text(subtitle, fontSize = 11.sp, color = PulseColors.TextSecondary)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = PulseColors.Primary,
                uncheckedThumbColor = PulseColors.TextSecondary,
                uncheckedTrackColor = PulseColors.SurfaceElevated
            )
        )
    }
}

@Composable
private fun CapabilityPill(label: String, supported: Boolean) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (supported) PulseColors.Success.copy(alpha = 0.14f) else PulseColors.SurfaceElevated
    ) {
        Text(
            text = (if (supported) "✓ " else "— ") + label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = if (supported) PulseColors.Success else PulseColors.TextSecondary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
