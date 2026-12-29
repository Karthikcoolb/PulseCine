package com.pulsecine.app.ui

import android.app.Activity
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.TeeAudioProcessor
import androidx.media3.ui.PlayerView
import com.pulsecine.app.dsp.HapticFrame
import com.pulsecine.app.dsp.HapticMode
import com.pulsecine.app.dsp.HapticSettings
import com.pulsecine.app.haptics.SidecarAhapTrack
import com.pulsecine.app.haptics.TieredHapticEngine
import com.pulsecine.app.player.HapticAudioBufferSink
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    videoUri: Uri,
    hapticEngine: TieredHapticEngine,
    sidecarAhap: SidecarAhapTrack?,
    settings: HapticSettings,
    onSettingsChange: (HapticSettings) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = context as? Activity

    val latestSettings by rememberUpdatedState(settings)
    var latestFrame by remember { mutableStateOf(HapticFrame()) }
    var isPlaying by remember { mutableStateOf(true) }
    var showTuningPanel by remember { mutableStateOf(false) }
    var isLandscape by remember { mutableStateOf(false) }

    val history = remember { mutableStateListOf<Float>().apply { repeat(36) { add(0f) } } }

    // Push incoming DSP frame into telemetry bar
    LaunchedEffect(latestFrame) {
        if (history.size >= 36) history.removeAt(0)
        history.add(latestFrame.intensity.coerceIn(0f, 1f))
    }

    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val bufferSink = remember {
        HapticAudioBufferSink(
            settingsProvider = { latestSettings },
            activePredicate = { isPlaying && sidecarAhap == null },
            onHapticFrame = { frame ->
                hapticEngine.submitFrame(frame, latestSettings) { effective ->
                    mainHandler.post { latestFrame = effective }
                }
            }
        )
    }

    val exoPlayer = remember(videoUri) {
        val renderersFactory = object : DefaultRenderersFactory(context) {
            override fun buildAudioSink(
                context: android.content.Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(TeeAudioProcessor(bufferSink)))
                    .build()
            }
        }

        ExoPlayer.Builder(context, renderersFactory)
            .build()
            .apply {
                setMediaItem(MediaItem.fromUri(videoUri))
                prepare()
                playWhenReady = true
            }
    }

    // Listen to play/pause/seek to cancel haptics immediately when paused or scrubbed
    DisposableEffect(exoPlayer) {
        hapticEngine.startSensors()
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (!playing) {
                    hapticEngine.cancel()
                    latestFrame = HapticFrame()
                }
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                hapticEngine.cancel()
                sidecarAhap?.resetTo(newPosition.positionMs)
            }
        }
        exoPlayer.addListener(listener)

        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
            bufferSink.release()
            hapticEngine.cancel()
            hapticEngine.stopSensors()
            // Restore portrait & system bars on exit
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            activity?.window?.let { window ->
                val controller = WindowCompat.getInsetsController(window, view)
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Keep system bars hidden in landscape
    LaunchedEffect(isLandscape) {
        activity?.let { act ->
            act.requestedOrientation = if (isLandscape) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
            val controller = WindowCompat.getInsetsController(act.window, view)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (isLandscape) {
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Sidecar .ahap playback loop (when a sidecar file is loaded!)
    LaunchedEffect(sidecarAhap, exoPlayer) {
        if (sidecarAhap == null) return@LaunchedEffect
        sidecarAhap.resetTo(exoPlayer.currentPosition)
        while (true) {
            if (exoPlayer.isPlaying && latestSettings.enabled) {
                val pos = exoPlayer.currentPosition
                val due = sidecarAhap.collectDueEvents(pos)
                due.forEach { ev ->
                    hapticEngine.playAhapEvent(
                        intensity = ev.intensity,
                        sharpness = ev.sharpness,
                        durationMs = ev.durationMs,
                        isTransient = ev.isTransient,
                        settings = latestSettings
                    )
                    latestFrame = HapticFrame(
                        intensity = (ev.intensity * latestSettings.intensity).coerceIn(0f, 1f),
                        sharpness = ev.sharpness,
                        impactStrength = if (ev.isTransient) ev.intensity else 0f,
                        bassEnergy = ev.intensity,
                        midEnergy = ev.sharpness,
                        timestampMs = pos
                    )
                }
            }
            delay(16L)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Video Player Surface
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = true
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { it.player = exoPlayer },
            modifier = Modifier.fillMaxSize()
        )

        // Top Floating Control Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }

            // Status Pill
            val statusText: String
            val statusColor: Color
            when {
                !settings.enabled -> {
                    statusText = "HAPTICS OFF"
                    statusColor = PulseColors.TextSecondary
                }
                latestFrame.isTableMuted -> {
                    statusText = "TABLE MUTED"
                    statusColor = PulseColors.Secondary
                }
                sidecarAhap != null -> {
                    statusText = "AHAP SYNC"
                    statusColor = PulseColors.Secondary
                }
                latestFrame.isSpeechGated -> {
                    statusText = "VOICE GATED"
                    statusColor = PulseColors.Info
                }
                else -> {
                    statusText = settings.mode.displayName.uppercase()
                    statusColor = PulseColors.Primary
                }
            }

            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.7f)),
                modifier = Modifier.clickable {
                    onSettingsChange(settings.copy(enabled = !settings.enabled))
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Vibration,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = statusText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            IconButton(onClick = { showTuningPanel = !showTuningPanel }) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Haptic Tuning",
                    tint = if (showTuningPanel) PulseColors.Primary else Color.White
                )
            }
            IconButton(onClick = { isLandscape = !isLandscape }) {
                Icon(
                    imageVector = Icons.Rounded.ScreenRotation,
                    contentDescription = "Rotate",
                    tint = Color.White
                )
            }
        }

        // Live Haptic Telemetry Strip (compact, sleek, non-intrusive)
        if (!isLandscape) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PulseColors.Surface.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, PulseColors.Outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.width(68.dp)) {
                            Text(
                                text = "PULSE",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = PulseColors.TextSecondary
                            )
                            Text(
                                text = "${(latestFrame.intensity * 100).roundToInt()}%",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (latestFrame.intensity > 0.55f) PulseColors.Primary else PulseColors.TextPrimary
                            )
                        }
                        HapticTelemetryBars(
                            bars = history,
                            muted = !settings.enabled || latestFrame.isTableMuted,
                            speechGated = latestFrame.isSpeechGated,
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                        )
                    }
                }
            }
        }

        // Quick Tuning Overlay Panel
        AnimatedVisibility(
            visible = showTuningPanel,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 56.dp, end = 12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = PulseColors.Surface.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, PulseColors.Outline),
                modifier = Modifier.width(270.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Live Haptic Controls",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = PulseColors.TextPrimary
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HapticMode.entries.forEach { mode ->
                            val selected = settings.mode == mode
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) PulseColors.Primary else PulseColors.SurfaceElevated,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        onSettingsChange(
                                            settings.copy(
                                                mode = mode,
                                                speechSuppression = mode.defaultSpeechSuppression
                                            )
                                        )
                                    }
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = mode.displayName.split(" ").first(),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "Intensity: ${(settings.intensity * 100).roundToInt()}%",
                        fontSize = 12.sp,
                        color = PulseColors.TextPrimary
                    )
                    Slider(
                        value = settings.intensity,
                        onValueChange = { onSettingsChange(settings.copy(intensity = it)) },
                        valueRange = 0.2f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = PulseColors.Primary,
                            activeTrackColor = PulseColors.Primary
                        )
                    )

                    Text(
                        text = "BT Delay: +${settings.bluetoothDelayMs} ms",
                        fontSize = 12.sp,
                        color = PulseColors.Info
                    )
                    Slider(
                        value = settings.bluetoothDelayMs.toFloat(),
                        onValueChange = {
                            onSettingsChange(settings.copy(bluetoothDelayMs = (it / 10f).roundToInt() * 10))
                        },
                        valueRange = 0f..400f,
                        colors = SliderDefaults.colors(
                            thumbColor = PulseColors.Info,
                            activeTrackColor = PulseColors.Info
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun HapticTelemetryBars(
    bars: List<Float>,
    muted: Boolean,
    speechGated: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (bars.isEmpty()) return@Canvas
        val count = bars.size
        val gap = 3.dp.toPx()
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
        val midY = size.height / 2f

        for (i in 0 until count) {
            val v = if (muted) 0.05f else bars[i].coerceIn(0.06f, 1f)
            val barH = (size.height * v).coerceAtLeast(4f)
            val color = when {
                muted -> PulseColors.Outline
                speechGated -> PulseColors.Info.copy(alpha = 0.7f)
                v > 0.68f -> PulseColors.Primary
                v > 0.35f -> PulseColors.Secondary
                else -> PulseColors.Secondary.copy(alpha = 0.55f)
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(i * (barWidth + gap), midY - barH / 2f),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
