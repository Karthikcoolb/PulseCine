package com.pulsecine.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulsecine.app.dsp.HapticMode
import com.pulsecine.app.dsp.HapticSettings
import com.pulsecine.app.haptics.HapticCapability
import com.pulsecine.app.haptics.HapticTier
import com.pulsecine.app.haptics.SidecarAhapTrack
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HapticsSettingsSheet(
    capability: HapticCapability,
    settings: HapticSettings,
    showPulseBar: Boolean,
    loadedAhap: SidecarAhapTrack?,
    ahapError: String?,
    includeDemosAndHardware: Boolean,
    onSettingsChange: (HapticSettings) -> Unit,
    onShowPulseBarChange: (Boolean) -> Unit,
    onPickAhap: () -> Unit,
    onClearAhap: () -> Unit,
    onDemoF1: () -> Unit,
    onDemoExplosion: () -> Unit,
    onDemoPitStop: () -> Unit,
    onDemoHeartbeat: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PulseColors.Surface,
        contentColor = PulseColors.TextPrimary
    ) {
        HapticsSettingsContent(
            capability = capability,
            settings = settings,
            showPulseBar = showPulseBar,
            loadedAhap = loadedAhap,
            ahapError = ahapError,
            includeDemosAndHardware = includeDemosAndHardware,
            onSettingsChange = onSettingsChange,
            onShowPulseBarChange = onShowPulseBarChange,
            onPickAhap = onPickAhap,
            onClearAhap = onClearAhap,
            onDemoF1 = onDemoF1,
            onDemoExplosion = onDemoExplosion,
            onDemoPitStop = onDemoPitStop,
            onDemoHeartbeat = onDemoHeartbeat,
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HapticsSettingsContent(
    capability: HapticCapability,
    settings: HapticSettings,
    showPulseBar: Boolean,
    loadedAhap: SidecarAhapTrack?,
    ahapError: String?,
    includeDemosAndHardware: Boolean,
    onSettingsChange: (HapticSettings) -> Unit,
    onShowPulseBarChange: (Boolean) -> Unit,
    onPickAhap: () -> Unit,
    onClearAhap: () -> Unit,
    onDemoF1: () -> Unit,
    onDemoExplosion: () -> Unit,
    onDemoPitStop: () -> Unit,
    onDemoHeartbeat: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header + Master Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Vibration,
                contentDescription = null,
                tint = if (settings.enabled) PulseColors.Primary else PulseColors.TextSecondary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Haptics Engine",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = PulseColors.TextPrimary
                )
                Text(
                    text = if (settings.enabled) "Active during video playback" else "Disabled",
                    fontSize = 12.sp,
                    color = PulseColors.TextSecondary
                )
            }
            Switch(
                checked = settings.enabled,
                onCheckedChange = { onSettingsChange(settings.copy(enabled = it)) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = PulseColors.Primary,
                    uncheckedThumbColor = PulseColors.TextSecondary,
                    uncheckedTrackColor = PulseColors.SurfaceElevated
                )
            )
        }

        // Mode Pills
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "PROFILE",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = PulseColors.TextSecondary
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
                        border = BorderStroke(1.dp, if (selected) PulseColors.Primary else PulseColors.Outline),
                        modifier = Modifier.clickable {
                            onSettingsChange(
                                settings.copy(
                                    mode = mode,
                                    speechSuppression = mode.defaultSpeechSuppression
                                )
                            )
                        }
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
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
        }

        // Sliders
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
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

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Bluetooth Audio Delay", fontSize = 13.sp, color = PulseColors.TextPrimary)
                Text(
                    if (settings.bluetoothDelayMs == 0) "0 ms" else "+${settings.bluetoothDelayMs} ms",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = PulseColors.Info
                )
            }
            Slider(
                value = settings.bluetoothDelayMs.toFloat(),
                onValueChange = {
                    onSettingsChange(settings.copy(bluetoothDelayMs = (it / 10f).roundToInt() * 10))
                },
                valueRange = 0f..400f,
                colors = SliderDefaults.colors(
                    thumbColor = PulseColors.Info,
                    activeTrackColor = PulseColors.Info,
                    inactiveTrackColor = PulseColors.SurfaceElevated
                )
            )
        }

        // Switches
        SheetSwitchRow(
            title = "Dialogue Suppression",
            subtitle = "Keep talking scenes calm so action hits harder",
            checked = settings.speechSuppression,
            onCheckedChange = { onSettingsChange(settings.copy(speechSuppression = it)) }
        )
        SheetSwitchRow(
            title = "Table-Mode Auto-Mute",
            subtitle = "Pause vibrations when phone rests flat & still",
            checked = settings.tableAutoMute,
            onCheckedChange = { onSettingsChange(settings.copy(tableAutoMute = it)) }
        )
        SheetSwitchRow(
            title = "Show Pulse Visualizer in Player",
            subtitle = "Subtle live meter when controls are visible",
            checked = showPulseBar,
            onCheckedChange = onShowPulseBarChange
        )

        // Sidecar .AHAP loader
        HorizontalDivider(color = PulseColors.Outline)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "SIDECAR HAPTIC TRACK (.AHAP)",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = PulseColors.TextSecondary
            )
            if (loadedAhap != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PulseColors.Secondary.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, PulseColors.Secondary.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = PulseColors.Secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${loadedAhap.name} · ${loadedAhap.events.size} cues",
                            fontSize = 12.sp,
                            color = PulseColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onClearAhap, modifier = Modifier.size(28.dp)) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Remove AHAP",
                                tint = PulseColors.TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onPickAhap,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, PulseColors.Outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        Icons.Rounded.Subtitles,
                        contentDescription = null,
                        tint = PulseColors.TextPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Load .ahap Sidecar File", color = PulseColors.TextPrimary, fontSize = 13.sp)
                }
            }
            if (!ahapError.isNullOrBlank()) {
                Text(ahapError, fontSize = 12.sp, color = PulseColors.Primary)
            }
        }

        if (includeDemosAndHardware) {
            HorizontalDivider(color = PulseColors.Outline)

            // Motor test demos
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "TEST MOTOR",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = PulseColors.TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SheetDemoChip("F1 Rev", Icons.Rounded.Speed, PulseColors.Primary, onDemoF1, Modifier.weight(1f))
                    SheetDemoChip("Explosion", Icons.Rounded.Bolt, PulseColors.Secondary, onDemoExplosion, Modifier.weight(1f))
                    SheetDemoChip("Pit Stop", Icons.Rounded.GraphicEq, Color(0xFFFF6B35), onDemoPitStop, Modifier.weight(1f))
                    SheetDemoChip("Heartbeat", Icons.Rounded.Favorite, Color(0xFFFF4F8B), onDemoHeartbeat, Modifier.weight(1f))
                }
            }

            // Hardware tier card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PulseColors.SurfaceElevated,
                border = BorderStroke(1.dp, PulseColors.Outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Memory, contentDescription = null, tint = PulseColors.Secondary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(capability.deviceModel, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = PulseColors.TextPrimary)
                        Spacer(modifier = Modifier.weight(1f))
                        Text(capability.androidVersionLabel, fontSize = 11.sp, color = PulseColors.TextSecondary)
                    }
                    Text(
                        text = "${capability.tier.badge} — ${capability.tier.detail}",
                        fontSize = 11.sp,
                        color = when (capability.tier) {
                            HapticTier.PWLE_ENVELOPE -> PulseColors.Success
                            HapticTier.PRIMITIVES_AND_WAVEFORM -> PulseColors.Secondary
                            else -> PulseColors.TextSecondary
                        }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TierPill("Amplitude", capability.hasAmplitudeControl)
                        TierPill("Primitives (${capability.supportedPrimitiveIds.size})", capability.supportsPrimitives)
                        TierPill("PWLE", capability.supportsEnvelopeEffects)
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun SheetSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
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
private fun SheetDemoChip(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = PulseColors.SurfaceElevated,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            Text(label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = PulseColors.TextPrimary, maxLines = 1)
        }
    }
}

@Composable
private fun TierPill(label: String, supported: Boolean) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (supported) PulseColors.Success.copy(alpha = 0.14f) else PulseColors.Surface
    ) {
        Text(
            text = (if (supported) "✓ " else "— ") + label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = if (supported) PulseColors.Success else PulseColors.TextSecondary,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}
