package com.pulsecine.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulsecine.app.BuildConfig
import com.pulsecine.app.R
import com.pulsecine.app.data.VideoPreferences
import com.pulsecine.app.dsp.HapticEngineMode
import com.pulsecine.app.dsp.HapticFeel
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
    videoPrefs: VideoPreferences,
    loadedAhap: SidecarAhapTrack?,
    ahapError: String?,
    onSettingsChange: (HapticSettings) -> Unit,
    onVideoPrefsChange: (VideoPreferences) -> Unit,
    onPickAhap: () -> Unit,
    onClearAhap: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = RumblexThemeTokens.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = p.surface,
        contentColor = p.textPrimary
    ) {
        HapticsControlsSection(
            capability = capability,
            settings = settings,
            videoPrefs = videoPrefs,
            loadedAhap = loadedAhap,
            ahapError = ahapError,
            includeDemosAndHardware = false,
            onSettingsChange = onSettingsChange,
            onVideoPrefsChange = onVideoPrefsChange,
            onPickAhap = onPickAhap,
            onClearAhap = onClearAhap,
            onDemoF1 = {},
            onDemoExplosion = {},
            onDemoPitStop = {},
            onDemoHeartbeat = {},
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp)
        )
    }
}

@Composable
fun FullSettingsPage(
    themeId: AppThemeId,
    capability: HapticCapability,
    settings: HapticSettings,
    videoPrefs: VideoPreferences,
    loadedAhap: SidecarAhapTrack?,
    ahapError: String?,
    onThemeChange: (AppThemeId) -> Unit,
    onSettingsChange: (HapticSettings) -> Unit,
    onVideoPrefsChange: (VideoPreferences) -> Unit,
    onPickAhap: () -> Unit,
    onClearAhap: () -> Unit,
    onDemoF1: () -> Unit,
    onDemoExplosion: () -> Unit,
    onDemoPitStop: () -> Unit,
    onDemoHeartbeat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = RumblexThemeTokens.palette
    val uriHandler = LocalUriHandler.current

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Appearance / Themes
        SettingsCard(title = "Appearance") {
            ThemeSwatchPicker(selected = themeId, onSelect = onThemeChange)
        }

        // Haptics
        SettingsCard(title = "Haptics") {
            HapticsControlsSection(
                capability = capability,
                settings = settings,
                videoPrefs = videoPrefs,
                loadedAhap = loadedAhap,
                ahapError = ahapError,
                includeDemosAndHardware = true,
                onSettingsChange = onSettingsChange,
                onVideoPrefsChange = onVideoPrefsChange,
                onPickAhap = onPickAhap,
                onClearAhap = onClearAhap,
                onDemoF1 = onDemoF1,
                onDemoExplosion = onDemoExplosion,
                onDemoPitStop = onDemoPitStop,
                onDemoHeartbeat = onDemoHeartbeat
            )
        }

        // Video & Gestures
        SettingsCard(title = "Video & Gestures") {
            SettingSwitchRow(
                title = "Auto Picture-in-Picture",
                subtitle = "Keep video floating when pressing Home",
                checked = videoPrefs.autoPip,
                onCheckedChange = { onVideoPrefsChange(videoPrefs.copy(autoPip = it)) }
            )
            SettingSwitchRow(
                title = "Resume Playback",
                subtitle = "Continue from where you left off",
                checked = videoPrefs.resumePlayback,
                onCheckedChange = { onVideoPrefsChange(videoPrefs.copy(resumePlayback = it)) }
            )
            SettingSwitchRow(
                title = "Horizontal Swipe Seek",
                subtitle = "Swipe right/left to seek forward or back",
                checked = videoPrefs.swipeSeekEnabled,
                onCheckedChange = { onVideoPrefsChange(videoPrefs.copy(swipeSeekEnabled = it)) }
            )
            SettingSwitchRow(
                title = "Brightness & Volume Swipes",
                subtitle = "Vertical swipe left/right side",
                checked = videoPrefs.swipeBrightnessVolumeEnabled,
                onCheckedChange = { onVideoPrefsChange(videoPrefs.copy(swipeBrightnessVolumeEnabled = it)) }
            )
            SettingSwitchRow(
                title = "Pinch to Zoom",
                subtitle = "Pinch out to zoom in (up to 3×)",
                checked = videoPrefs.pinchZoomEnabled,
                onCheckedChange = { onVideoPrefsChange(videoPrefs.copy(pinchZoomEnabled = it)) }
            )
            SettingSwitchRow(
                title = "Loop Video by Default",
                checked = videoPrefs.loopByDefault,
                onCheckedChange = { onVideoPrefsChange(videoPrefs.copy(loopByDefault = it)) }
            )
            SettingSwitchRow(
                title = "Prefer Software Decoder",
                subtitle = "Fallback if a file fails hardware decoding",
                checked = videoPrefs.preferSoftwareDecoder,
                onCheckedChange = { onVideoPrefsChange(videoPrefs.copy(preferSoftwareDecoder = it)) }
            )
        }

        // About Section
        SettingsCard(title = "About") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.app_logo),
                    contentDescription = "Rumblex",
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Rumblex",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = p.textPrimary
                    )
                    Text(
                        text = "Version ${BuildConfig.VERSION_NAME}",
                        fontSize = 12.sp,
                        color = p.textSecondary
                    )
                }
            }
            HorizontalDivider(color = p.outline)
            AboutRow("Developed by", "Karthik")
            AboutRow("License", "MIT License")
            AboutRow("Source Code", "github.com/Karthikcoolb/PulseCine") {
                try {
                    uriHandler.openUri("https://github.com/Karthikcoolb/PulseCine")
                } catch (_: Throwable) {
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HapticsControlsSection(
    capability: HapticCapability,
    settings: HapticSettings,
    videoPrefs: VideoPreferences,
    loadedAhap: SidecarAhapTrack?,
    ahapError: String?,
    includeDemosAndHardware: Boolean,
    onSettingsChange: (HapticSettings) -> Unit,
    onVideoPrefsChange: (VideoPreferences) -> Unit,
    onPickAhap: () -> Unit,
    onClearAhap: () -> Unit,
    onDemoF1: () -> Unit,
    onDemoExplosion: () -> Unit,
    onDemoPitStop: () -> Unit,
    onDemoHeartbeat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = RumblexThemeTokens.palette

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SettingSwitchRow(
            title = "Enable Haptics",
            subtitle = if (settings.enabled) "Active during playback" else "Off",
            checked = settings.enabled,
            onCheckedChange = { onSettingsChange(settings.copy(enabled = it)) }
        )

        // Response Feel (Punchy Only default)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionLabel("Response Feel")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HapticFeel.entries.forEach { feel ->
                    val selected = settings.feel == feel
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) p.primary.copy(alpha = 0.16f) else p.surfaceElevated,
                        border = BorderStroke(1.dp, if (selected) p.primary else p.outline),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSettingsChange(settings.copy(feel = feel)) }
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = feel.displayName.split(" ").first(),
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) p.primary else p.textPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            Text(
                text = settings.feel.subtitle,
                fontSize = 11.sp,
                color = p.textSecondary
            )
        }

        // Engine Mode (Smart DSP vs Hardware Accel HapticGenerator)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionLabel("Processing Engine")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HapticEngineMode.entries.forEach { engine ->
                    val selected = settings.engineMode == engine
                    val enabled = engine == HapticEngineMode.SMART_DSP || capability.supportsHardwareHapticGenerator
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) p.primary.copy(alpha = 0.16f) else p.surfaceElevated,
                        border = BorderStroke(1.dp, if (selected) p.primary else p.outline),
                        modifier = Modifier
                            .weight(1f)
                            .clickable(enabled = enabled) {
                                onSettingsChange(settings.copy(engineMode = engine))
                            }
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            Text(
                                text = engine.displayName,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = when {
                                    !enabled -> p.textSecondary.copy(alpha = 0.5f)
                                    selected -> p.primary
                                    else -> p.textPrimary
                                }
                            )
                            Text(
                                text = if (!enabled) "Unsupported on device" else engine.subtitle,
                                fontSize = 10.sp,
                                color = p.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Tuning Profile
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionLabel("Profile")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HapticMode.entries.forEach { mode ->
                    val selected = settings.mode == mode
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) p.primary.copy(alpha = 0.16f) else p.surfaceElevated,
                        border = BorderStroke(1.dp, if (selected) p.primary else p.outline),
                        modifier = Modifier.clickable { onSettingsChange(settings.copy(mode = mode)) }
                    ) {
                        Text(
                            text = mode.displayName,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) p.primary else p.textPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // Sliders (clean circular thumb)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Intensity", fontSize = 13.sp, color = p.textPrimary)
                Text("${(settings.intensity * 100).roundToInt()}%", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.primary)
            }
            CleanSlider(
                value = settings.intensity,
                onValueChange = { onSettingsChange(settings.copy(intensity = it)) },
                valueRange = 0.2f..1.0f,
                accentColor = p.primary,
                trackColor = p.surfaceElevated
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Sensitivity", fontSize = 13.sp, color = p.textPrimary)
                Text(
                    when {
                        settings.sensitivity < 0.35f -> "Strict"
                        settings.sensitivity > 0.70f -> "High"
                        else -> "Normal"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.secondary
                )
            }
            CleanSlider(
                value = settings.sensitivity,
                onValueChange = { onSettingsChange(settings.copy(sensitivity = it)) },
                valueRange = 0.0f..1.0f,
                accentColor = p.secondary,
                trackColor = p.surfaceElevated
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Bluetooth Delay", fontSize = 13.sp, color = p.textPrimary)
                Text(
                    if (settings.bluetoothDelayMs == 0) "0 ms" else "+${settings.bluetoothDelayMs} ms",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.info
                )
            }
            CleanSlider(
                value = settings.bluetoothDelayMs.toFloat(),
                onValueChange = {
                    onSettingsChange(settings.copy(bluetoothDelayMs = (it / 10f).roundToInt() * 10))
                },
                valueRange = 0f..400f,
                accentColor = p.info,
                trackColor = p.surfaceElevated
            )
        }

        SettingSwitchRow(
            title = "Dialogue Suppression",
            subtitle = "Ignore voices during quiet scenes",
            checked = settings.speechSuppression,
            onCheckedChange = { onSettingsChange(settings.copy(speechSuppression = it)) }
        )
        SettingSwitchRow(
            title = "Table Auto-Mute",
            subtitle = "Pause when resting flat and still",
            checked = settings.tableAutoMute,
            onCheckedChange = { onSettingsChange(settings.copy(tableAutoMute = it)) }
        )
        SettingSwitchRow(
            title = "Pulse Meter in Player",
            checked = videoPrefs.showPulseBar,
            onCheckedChange = { onVideoPrefsChange(videoPrefs.copy(showPulseBar = it)) }
        )

        // Sidecar .AHAP
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionLabel("Sidecar Track (.ahap)")
            if (loadedAhap != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = p.surfaceElevated,
                    border = BorderStroke(1.dp, p.secondary.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = p.secondary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${loadedAhap.name} · ${loadedAhap.events.size} cues",
                            fontSize = 12.sp,
                            color = p.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onClearAhap, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = p.textSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onPickAhap,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, p.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Subtitles, contentDescription = null, tint = p.textPrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Load .ahap File", color = p.textPrimary, fontSize = 13.sp)
                }
            }
            if (!ahapError.isNullOrBlank()) {
                Text(ahapError, fontSize = 11.sp, color = p.primary)
            }
        }

        if (includeDemosAndHardware) {
            HorizontalDivider(color = p.outline)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("Motor Test")
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DemoChip("Rev", Icons.Rounded.Speed, p.primary, onDemoF1, Modifier.weight(1f))
                    DemoChip("Boom", Icons.Rounded.Bolt, p.secondary, onDemoExplosion, Modifier.weight(1f))
                    DemoChip("Tap", Icons.Rounded.GraphicEq, p.info, onDemoPitStop, Modifier.weight(1f))
                    DemoChip("Beat", Icons.Rounded.Favorite, Color(0xFFEC4899), onDemoHeartbeat, Modifier.weight(1f))
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = p.surfaceElevated,
                border = BorderStroke(1.dp, p.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${capability.deviceModel} · ${capability.androidVersionLabel}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = p.textPrimary
                    )
                    Text(
                        text = capability.tier.badge,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = when (capability.tier) {
                            HapticTier.PWLE_ENVELOPE -> p.success
                            HapticTier.PRIMITIVES_AND_WAVEFORM -> p.secondary
                            else -> p.textSecondary
                        }
                    )
                    Text(
                        text = "HW HapticGenerator: ${if (capability.supportsHardwareHapticGenerator) "Available" else "Unavailable"} · Primitives: ${capability.supportedPrimitiveIds.size}",
                        fontSize = 10.5.sp,
                        color = p.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    val p = RumblexThemeTokens.palette
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title.uppercase(),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.9.sp,
            color = p.textSecondary,
            modifier = Modifier.padding(start = 4.dp)
        )
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = p.surface,
            border = BorderStroke(1.dp, p.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun AboutRow(label: String, value: String, onClick: (() -> Unit)? = null) {
    val p = RumblexThemeTokens.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 13.sp, color = p.textSecondary)
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = if (onClick != null) p.primary else p.textPrimary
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
    val p = RumblexThemeTokens.palette
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = p.surfaceElevated,
        border = BorderStroke(1.dp, p.outline),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
            Text(label, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, color = p.textPrimary)
        }
    }
}
