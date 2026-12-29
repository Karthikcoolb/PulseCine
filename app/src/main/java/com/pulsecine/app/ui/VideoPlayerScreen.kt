package com.pulsecine.app.ui

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.pulsecine.app.data.formatDuration
import com.pulsecine.app.dsp.HapticFrame
import com.pulsecine.app.dsp.HapticSettings
import com.pulsecine.app.haptics.HapticCapability
import com.pulsecine.app.haptics.SidecarAhapTrack
import com.pulsecine.app.haptics.TieredHapticEngine
import com.pulsecine.app.player.HapticAudioBufferSink
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val SPEED_OPTIONS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    videoUri: Uri,
    videoTitle: String,
    initialPositionMs: Long,
    capability: HapticCapability,
    hapticEngine: TieredHapticEngine,
    sidecarAhap: SidecarAhapTrack?,
    ahapError: String?,
    settings: HapticSettings,
    showPulseBar: Boolean,
    onSettingsChange: (HapticSettings) -> Unit,
    onShowPulseBarChange: (Boolean) -> Unit,
    onPickAhap: () -> Unit,
    onClearAhap: () -> Unit,
    onSaveProgress: (Long, Long) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = context as? Activity
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }
    val maxVolume = remember { audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15 }

    val latestSettings by rememberUpdatedState(settings)
    var latestFrame by remember { mutableStateOf(HapticFrame()) }
    var isPlaying by remember { mutableStateOf(true) }
    var positionMs by remember { mutableLongStateOf(initialPositionMs) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var isScrubbing by remember { mutableStateOf(false) }

    var controlsVisible by remember { mutableStateOf(true) }
    var controlInteractionTick by remember { mutableIntStateOf(0) }
    var showHapticsSheet by remember { mutableStateOf(false) }
    var isLandscape by remember { mutableStateOf(false) }
    var speedIndex by remember { mutableIntStateOf(2) } // 1.0x
    var resizeModeIndex by remember { mutableIntStateOf(0) } // FIT

    // Gesture HUD state
    var gestureHudLabel by remember { mutableStateOf<String?>(null) }
    var gestureHudLevel by remember { mutableFloatStateOf(0f) }
    var gestureHudIsBrightness by remember { mutableStateOf(false) }
    var seekBadgeText by remember { mutableStateOf<String?>(null) }
    var seekBadgeTick by remember { mutableIntStateOf(0) }

    val resizeModes = listOf(
        AspectRatioFrameLayout.RESIZE_MODE_FIT to "FIT",
        AspectRatioFrameLayout.RESIZE_MODE_ZOOM to "ZOOM",
        AspectRatioFrameLayout.RESIZE_MODE_FILL to "FILL"
    )

    val history = remember { mutableStateListOf<Float>().apply { repeat(32) { add(0f) } } }

    LaunchedEffect(latestFrame) {
        if (history.size >= 32) history.removeAt(0)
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
                context: Context,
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
                if (initialPositionMs > 0L) seekTo(initialPositionMs)
                prepare()
                playWhenReady = true
            }
    }

    // Track playback position smoothly
    LaunchedEffect(exoPlayer, isScrubbing) {
        while (true) {
            if (!isScrubbing) {
                positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            }
            val dur = exoPlayer.duration
            if (dur > 0L) durationMs = dur
            delay(250L)
        }
    }

    // Auto-hide controls after 3.5 seconds while playing
    LaunchedEffect(controlsVisible, isPlaying, controlInteractionTick, showHapticsSheet) {
        if (controlsVisible && isPlaying && !showHapticsSheet) {
            delay(3500L)
            controlsVisible = false
        }
    }

    // Clear double-tap seek feedback pill
    LaunchedEffect(seekBadgeTick) {
        if (seekBadgeText != null) {
            delay(750L)
            seekBadgeText = null
        }
    }

    // Keep screen brightness restored & release resources cleanly
    DisposableEffect(exoPlayer) {
        hapticEngine.startSensors()
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (!playing) {
                    hapticEngine.cancel()
                    latestFrame = HapticFrame()
                    onSaveProgress(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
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
            onSaveProgress(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
            exoPlayer.removeListener(listener)
            exoPlayer.release()
            bufferSink.release()
            hapticEngine.cancel()
            hapticEngine.stopSensors()
            activity?.let { act ->
                val lp = act.window.attributes
                lp.screenBrightness = -1f
                act.window.attributes = lp
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                val controller = WindowCompat.getInsetsController(act.window, view)
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // System bars handling
    LaunchedEffect(isLandscape, controlsVisible) {
        activity?.let { act ->
            act.requestedOrientation = if (isLandscape) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
            val controller = WindowCompat.getInsetsController(act.window, view)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (isLandscape || !controlsVisible) {
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Sidecar .ahap playback loop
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

    val currentResizeMode = resizeModes[resizeModeIndex].first

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Video surface (custom overlay replaces clunky default ExoPlayer controls)
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    resizeMode = currentResizeMode
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = {
                it.player = exoPlayer
                it.resizeMode = currentResizeMode
            },
            modifier = Modifier.fillMaxSize()
        )

        // MX Player / VLC-style gesture layer (tap, double-tap seek, left brightness, right volume)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            controlsVisible = !controlsVisible
                            controlInteractionTick++
                        },
                        onDoubleTap = { offset ->
                            val isLeft = offset.x < size.width / 2f
                            val delta = if (isLeft) -10_000L else 10_000L
                            val target = (exoPlayer.currentPosition + delta)
                                .coerceIn(0L, if (durationMs > 0L) durationMs else Long.MAX_VALUE)
                            exoPlayer.seekTo(target)
                            positionMs = target
                            seekBadgeText = if (isLeft) "« 10s" else "10s »"
                            seekBadgeTick++
                        }
                    )
                }
                .pointerInput(Unit) {
                    var startBrightness = 0.5f
                    var startVolume = 0f
                    var dragIsLeft = false
                    var accumulated = 0f
                    detectVerticalDragGestures(
                        onDragStart = { offset ->
                            dragIsLeft = offset.x < size.width / 2f
                            accumulated = 0f
                            gestureHudIsBrightness = dragIsLeft
                            if (dragIsLeft) {
                                val curr = activity?.window?.attributes?.screenBrightness ?: -1f
                                startBrightness = if (curr in 0f..1f) curr else 0.5f
                                gestureHudLevel = startBrightness
                                gestureHudLabel = "${(startBrightness * 100).roundToInt()}%"
                            } else {
                                val curr = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
                                startVolume = curr.toFloat() / maxVolume.toFloat()
                                gestureHudLevel = startVolume
                                gestureHudLabel = "${(startVolume * 100).roundToInt()}%"
                            }
                        },
                        onVerticalDrag = { _, dragAmount ->
                            accumulated -= dragAmount / (size.height * 0.65f)
                            if (dragIsLeft) {
                                val next = (startBrightness + accumulated).coerceIn(0.02f, 1.0f)
                                activity?.let { act ->
                                    val lp = act.window.attributes
                                    lp.screenBrightness = next
                                    act.window.attributes = lp
                                }
                                gestureHudLevel = next
                                gestureHudLabel = "${(next * 100).roundToInt()}%"
                            } else {
                                val next = (startVolume + accumulated).coerceIn(0f, 1f)
                                val vol = (next * maxVolume).roundToInt().coerceIn(0, maxVolume)
                                audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, vol, 0)
                                gestureHudLevel = next
                                gestureHudLabel = "${(next * 100).roundToInt()}%"
                            }
                        },
                        onDragEnd = { gestureHudLabel = null },
                        onDragCancel = { gestureHudLabel = null }
                    )
                }
        )

        // Gesture HUD Pill (Brightness / Volume)
        AnimatedVisibility(
            visible = gestureHudLabel != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.Black.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = if (gestureHudIsBrightness) Icons.Rounded.BrightnessHigh else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                    Box(
                        modifier = Modifier
                            .width(120.dp)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.25f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(gestureHudLevel.coerceIn(0f, 1f))
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(PulseColors.Primary)
                        )
                    }
                    Text(
                        text = gestureHudLabel ?: "",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Double-tap seek feedback pill
        AnimatedVisibility(
            visible = seekBadgeText != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 80.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.75f)
            ) {
                Text(
                    text = seekBadgeText ?: "",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                )
            }
        }

        // Player Controls Overlay
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.32f))
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.80f), Color.Transparent)
                            )
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                    Text(
                        text = videoTitle,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    val statusColor = when {
                        !settings.enabled -> PulseColors.TextSecondary
                        latestFrame.isTableMuted -> PulseColors.Secondary
                        sidecarAhap != null -> PulseColors.Secondary
                        latestFrame.isSpeechGated -> PulseColors.Info
                        else -> PulseColors.Primary
                    }
                    val statusLabel = when {
                        !settings.enabled -> "OFF"
                        latestFrame.isTableMuted -> "DESK"
                        sidecarAhap != null -> "AHAP"
                        else -> "VIB"
                    }

                    Surface(
                        shape = CircleShape,
                        color = statusColor.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.75f)),
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .clickable {
                                onSettingsChange(settings.copy(enabled = !settings.enabled))
                                controlInteractionTick++
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Vibration, contentDescription = null, tint = statusColor, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(statusLabel, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = statusColor)
                        }
                    }

                    IconButton(onClick = { showHapticsSheet = true }) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Haptics Settings", tint = Color.White)
                    }
                }

                // Center Play / Rewind / Forward controls
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(28.dp)
                ) {
                    IconButton(
                        onClick = {
                            val target = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                            exoPlayer.seekTo(target)
                            positionMs = target
                            controlInteractionTick++
                        },
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                    ) {
                        Icon(Icons.Rounded.Replay10, contentDescription = "Back 10s", tint = Color.White, modifier = Modifier.size(28.dp))
                    }

                    IconButton(
                        onClick = {
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            controlInteractionTick++
                        },
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(PulseColors.Primary.copy(alpha = 0.90f))
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(40.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            val target = (exoPlayer.currentPosition + 10_000L)
                                .coerceAtMost(if (durationMs > 0L) durationMs else Long.MAX_VALUE)
                            exoPlayer.seekTo(target)
                            positionMs = target
                            controlInteractionTick++
                        },
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                    ) {
                        Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10s", tint = Color.White, modifier = Modifier.size(28.dp))
                    }
                }

                // Bottom Bar: Scrubber + Speed + Aspect + Rotate + Optional Compact Pulse Meter
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                            )
                        )
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (showPulseBar && settings.enabled) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HapticTelemetryBars(
                                bars = history,
                                muted = latestFrame.isTableMuted,
                                speechGated = latestFrame.isSpeechGated,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = settings.mode.displayName.uppercase(),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = PulseColors.TextSecondary
                            )
                        }
                    }

                    Slider(
                        value = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f,
                        onValueChange = { frac ->
                            isScrubbing = true
                            positionMs = (frac * durationMs).toLong()
                            controlInteractionTick++
                        },
                        onValueChangeFinished = {
                            exoPlayer.seekTo(positionMs)
                            isScrubbing = false
                            controlInteractionTick++
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = PulseColors.Primary,
                            activeTrackColor = PulseColors.Primary,
                            inactiveTrackColor = Color.White.copy(alpha = 0.30f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${formatDuration(positionMs)} / ${formatDuration(durationMs)}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.weight(1f))

                        // Speed pill
                        val speed = SPEED_OPTIONS[speedIndex]
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White.copy(alpha = 0.14f),
                            modifier = Modifier
                                .clickable {
                                    speedIndex = (speedIndex + 1) % SPEED_OPTIONS.size
                                    exoPlayer.setPlaybackSpeed(SPEED_OPTIONS[speedIndex])
                                    controlInteractionTick++
                                }
                        ) {
                            Text(
                                text = "${speed}×",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))

                        // Aspect Ratio toggle
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White.copy(alpha = 0.14f),
                            modifier = Modifier.clickable {
                                resizeModeIndex = (resizeModeIndex + 1) % resizeModes.size
                                controlInteractionTick++
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.AspectRatio, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(resizeModes[resizeModeIndex].second, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                        Spacer(modifier = Modifier.width(4.dp))

                        IconButton(onClick = {
                            isLandscape = !isLandscape
                            controlInteractionTick++
                        }) {
                            Icon(Icons.Rounded.ScreenRotation, contentDescription = "Rotate", tint = Color.White)
                        }
                    }
                }
            }
        }
    }

    if (showHapticsSheet) {
        HapticsSettingsSheet(
            capability = capability,
            settings = settings,
            showPulseBar = showPulseBar,
            loadedAhap = sidecarAhap,
            ahapError = ahapError,
            includeDemosAndHardware = false,
            onSettingsChange = onSettingsChange,
            onShowPulseBarChange = onShowPulseBarChange,
            onPickAhap = onPickAhap,
            onClearAhap = onClearAhap,
            onDemoF1 = {},
            onDemoExplosion = {},
            onDemoPitStop = {},
            onDemoHeartbeat = {},
            onDismiss = { showHapticsSheet = false }
        )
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
            val v = if (muted) 0.08f else bars[i].coerceIn(0.08f, 1f)
            val barH = (size.height * v).coerceAtLeast(3f)
            val color = when {
                muted -> Color.White.copy(alpha = 0.25f)
                speechGated -> PulseColors.Info.copy(alpha = 0.72f)
                v > 0.65f -> PulseColors.Primary
                else -> PulseColors.Secondary.copy(alpha = 0.8f)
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
