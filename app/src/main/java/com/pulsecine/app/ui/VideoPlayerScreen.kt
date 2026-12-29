package com.pulsecine.app.ui

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.media.audiofx.HapticGenerator
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.TeeAudioProcessor
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.pulsecine.app.data.VideoPreferences
import com.pulsecine.app.data.formatDuration
import com.pulsecine.app.dsp.HapticEngineMode
import com.pulsecine.app.dsp.HapticFrame
import com.pulsecine.app.dsp.HapticSettings
import com.pulsecine.app.haptics.HapticCapability
import com.pulsecine.app.haptics.SidecarAhapTrack
import com.pulsecine.app.haptics.TieredHapticEngine
import com.pulsecine.app.player.HapticAudioBufferSink
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

private val SPEED_OPTIONS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
private val SLEEP_TIMER_MINUTES = listOf(0, 15, 30, 60)

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    videoUri: Uri,
    videoTitle: String,
    initialPositionMs: Long,
    subtitleUri: Uri?,
    isInPip: Boolean,
    capability: HapticCapability,
    hapticEngine: TieredHapticEngine,
    sidecarAhap: SidecarAhapTrack?,
    ahapError: String?,
    settings: HapticSettings,
    videoPrefs: VideoPreferences,
    onSettingsChange: (HapticSettings) -> Unit,
    onVideoPrefsChange: (VideoPreferences) -> Unit,
    onPickAhap: () -> Unit,
    onClearAhap: () -> Unit,
    onPickSubtitle: () -> Unit,
    onEnterPip: () -> Unit,
    onPlayingStateChange: (Boolean) -> Unit,
    onSaveProgress: (Long, Long) -> Unit,
    onBack: () -> Unit
) {
    val p = RumblexThemeTokens.palette
    val context = LocalContext.current
    val view = LocalView.current
    val activity = context as? Activity
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }
    val maxVolume = remember { audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15 }

    // CRITICAL FIX: System Back button returns to Home cleanly instead of closing the app
    var isLocked by remember { mutableStateOf(false) }
    var showHapticsSheet by remember { mutableStateOf(false) }
    BackHandler {
        when {
            showHapticsSheet -> showHapticsSheet = false
            isLocked -> isLocked = false
            else -> onBack()
        }
    }

    val latestSettings by rememberUpdatedState(settings)
    val latestVideoPrefs by rememberUpdatedState(videoPrefs)
    var latestFrame by remember { mutableStateOf(HapticFrame()) }
    var isPlaying by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var isLooping by remember { mutableStateOf(videoPrefs.loopByDefault) }
    var positionMs by remember { mutableLongStateOf(initialPositionMs) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var isScrubbing by remember { mutableStateOf(false) }

    var controlsVisible by remember { mutableStateOf(true) }
    var controlTick by remember { mutableIntStateOf(0) }
    var isLandscape by remember { mutableStateOf(false) }
    var speedIndex by remember { mutableIntStateOf(2) }
    var resizeModeIndex by remember { mutableIntStateOf(0) }
    var sleepTimerIdx by remember { mutableIntStateOf(0) }
    var sleepRemainingSec by remember { mutableIntStateOf(0) }

    // Zoom & pan state
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    // Gesture HUD state
    var gestureHudLabel by remember { mutableStateOf<String?>(null) }
    var gestureHudLevel by remember { mutableFloatStateOf(0f) }
    var gestureHudKind by remember { mutableStateOf("brightness") } // brightness | volume | seek
    var seekBadgeText by remember { mutableStateOf<String?>(null) }
    var seekBadgeTick by remember { mutableIntStateOf(0) }

    val resizeModes = listOf(
        AspectRatioFrameLayout.RESIZE_MODE_FIT to "FIT",
        AspectRatioFrameLayout.RESIZE_MODE_ZOOM to "ZOOM",
        AspectRatioFrameLayout.RESIZE_MODE_FILL to "FILL"
    )

    val history = remember { mutableStateListOf<Float>().apply { repeat(28) { add(0f) } } }
    LaunchedEffect(latestFrame) {
        if (history.size >= 28) history.removeAt(0)
        history.add(latestFrame.intensity.coerceIn(0f, 1f))
    }

    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val bufferSink = remember {
        HapticAudioBufferSink(
            settingsProvider = { latestSettings },
            activePredicate = {
                isPlaying &&
                    !isMuted &&
                    sidecarAhap == null &&
                    latestSettings.engineMode == HapticEngineMode.SMART_DSP
            },
            onHapticFrame = { frame ->
                hapticEngine.submitFrame(frame, latestSettings) { effective ->
                    mainHandler.post { latestFrame = effective }
                }
            }
        )
    }

    val exoPlayer = remember(videoUri, videoPrefs.preferSoftwareDecoder) {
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
        }.apply {
            setEnableDecoderFallback(true)
            setExtensionRendererMode(
                if (videoPrefs.preferSoftwareDecoder) {
                    DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
                } else {
                    DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF
                }
            )
        }

        ExoPlayer.Builder(context, renderersFactory)
            .build()
            .apply {
                val mediaItem = buildMediaItem(videoUri, subtitleUri)
                setMediaItem(mediaItem)
                repeatMode = if (isLooping) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                if (initialPositionMs > 0L) seekTo(initialPositionMs)
                prepare()
                playWhenReady = true
            }
    }

    // Attach optional subtitle when selected mid-playback
    LaunchedEffect(subtitleUri) {
        if (subtitleUri != null) {
            val pos = exoPlayer.currentPosition
            val wasPlaying = exoPlayer.isPlaying
            exoPlayer.setMediaItem(buildMediaItem(videoUri, subtitleUri), pos)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = wasPlaying
        }
    }

    // Hardware-accelerated Android HapticGenerator (when selected & supported)
    DisposableEffect(exoPlayer, settings.enabled, settings.engineMode) {
        var hwGen: HapticGenerator? = null
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            settings.enabled &&
            settings.engineMode == HapticEngineMode.HARDWARE_ACCEL &&
            capability.supportsHardwareHapticGenerator
        ) {
            try {
                val sessionId = exoPlayer.audioSessionId
                if (sessionId != C.AUDIO_SESSION_ID_UNSET) {
                    hwGen = HapticGenerator.create(sessionId)?.apply { enabled = true }
                }
            } catch (_: Throwable) {
                hwGen = null
            }
        }
        onDispose {
            try {
                hwGen?.enabled = false
                hwGen?.release()
            } catch (_: Throwable) {
            }
        }
    }

    // Track position & sleep timer
    LaunchedEffect(exoPlayer, isScrubbing) {
        while (true) {
            if (!isScrubbing) positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            val dur = exoPlayer.duration
            if (dur > 0L) durationMs = dur
            delay(250L)
        }
    }

    LaunchedEffect(sleepTimerIdx) {
        val mins = SLEEP_TIMER_MINUTES[sleepTimerIdx]
        if (mins == 0) {
            sleepRemainingSec = 0
            return@LaunchedEffect
        }
        sleepRemainingSec = mins * 60
        while (sleepRemainingSec > 0) {
            delay(1000L)
            if (exoPlayer.isPlaying) sleepRemainingSec--
        }
        exoPlayer.pause()
        sleepTimerIdx = 0
    }

    // Auto-hide controls while playing
    LaunchedEffect(controlsVisible, isPlaying, controlTick, showHapticsSheet) {
        if (controlsVisible && isPlaying && !showHapticsSheet) {
            delay(3500L)
            controlsVisible = false
        }
    }

    LaunchedEffect(seekBadgeTick) {
        if (seekBadgeText != null) {
            delay(750L)
            seekBadgeText = null
        }
    }

    DisposableEffect(exoPlayer) {
        hapticEngine.startSensors()
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                onPlayingStateChange(playing)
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
            onPlayingStateChange(false)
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
                WindowCompat.getInsetsController(act.window, view).show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    LaunchedEffect(isLandscape, controlsVisible, isInPip) {
        if (isInPip) return@LaunchedEffect
        activity?.let { act ->
            act.requestedOrientation = if (isLandscape) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
            val controller = WindowCompat.getInsetsController(act.window, view)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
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
            if (exoPlayer.isPlaying && !isMuted && latestSettings.enabled) {
                val pos = exoPlayer.currentPosition
                sidecarAhap.collectDueEvents(pos).forEach { ev ->
                    hapticEngine.playAhapEvent(ev.intensity, ev.sharpness, ev.durationMs, ev.isTransient, latestSettings)
                    latestFrame = HapticFrame(
                        intensity = (ev.intensity * latestSettings.intensity).coerceIn(0f, 1f),
                        sharpness = ev.sharpness,
                        impactStrength = if (ev.isTransient) ev.intensity else 0f,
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
        // Video surface with smooth pinch-to-zoom & pan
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
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = zoomScale,
                    scaleY = zoomScale,
                    translationX = panOffset.x,
                    translationY = panOffset.y
                )
        )

        // Gesture layer (disabled while in PiP)
        if (!isInPip) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    // Tap & double-tap seek
                    .pointerInput(isLocked) {
                        detectTapGestures(
                            onTap = {
                                controlsVisible = !controlsVisible
                                controlTick++
                            },
                            onDoubleTap = { offset ->
                                if (isLocked) return@detectTapGestures
                                val isLeft = offset.x < size.width / 2f
                                val delta = if (isLeft) -10_000L else 10_000L
                                val target = (exoPlayer.currentPosition + delta)
                                    .coerceIn(0L, if (durationMs > 0L) durationMs else Long.MAX_VALUE)
                                exoPlayer.seekTo(target)
                                positionMs = target
                                seekBadgeText = if (isLeft) "−10s" else "+10s"
                                seekBadgeTick++
                            }
                        )
                    }
                    // Unified multi-touch gesture handler:
                    // - 2 fingers: pinch out/in to zoom (1x-3x) + pan
                    // - 1 finger (zoomed): pan video
                    // - 1 finger (normal): horizontal swipe = seek, vertical left/right = brightness/volume
                    .pointerInput(isLocked) {
                        awaitEachGesture {
                            val firstDown = awaitFirstDown(requireUnconsumed = false)
                            if (isLocked) return@awaitEachGesture

                            val startX = firstDown.position.x
                            val startPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                            var pendingSeekMs = startPosMs
                            val currB = activity?.window?.attributes?.screenBrightness ?: -1f
                            val startBright = if (currB in 0f..1f) currB else 0.5f
                            val currV = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
                            val startVol = currV.toFloat() / maxVolume.toFloat()

                            var gestureMode = "none" // none | pinch | pan | seek | brightness | volume
                            var accumX = 0f
                            var accumY = 0f

                            while (true) {
                                val event = awaitPointerEvent()
                                val pressedCount = event.changes.count { it.pressed }
                                if (pressedCount == 0) break

                                if (pressedCount >= 2 && latestVideoPrefs.pinchZoomEnabled) {
                                    gestureMode = "pinch"
                                    val zoomChange = event.calculateZoom()
                                    val panChange = event.calculatePan()
                                    val newZoom = (zoomScale * zoomChange).coerceIn(1f, 3f)
                                    zoomScale = newZoom
                                    panOffset = if (newZoom > 1.01f) {
                                        val maxPanX = (size.width * (newZoom - 1f)) / 2f
                                        val maxPanY = (size.height * (newZoom - 1f)) / 2f
                                        Offset(
                                            (panOffset.x + panChange.x).coerceIn(-maxPanX, maxPanX),
                                            (panOffset.y + panChange.y).coerceIn(-maxPanY, maxPanY)
                                        )
                                    } else {
                                        Offset.Zero
                                    }
                                    event.changes.forEach { it.consume() }
                                } else if (pressedCount == 1 && gestureMode != "pinch") {
                                    val change = event.changes.first()
                                    val dx = change.position.x - change.previousPosition.x
                                    val dy = change.position.y - change.previousPosition.y
                                    accumX += dx
                                    accumY += dy

                                    if (gestureMode == "none" && zoomScale > 1.05f && (abs(accumX) > 10f || abs(accumY) > 10f)) {
                                        gestureMode = "pan"
                                    } else if (gestureMode == "none") {
                                        if (abs(accumX) > 22f && abs(accumX) > abs(accumY) * 1.25f) {
                                            if (latestVideoPrefs.swipeSeekEnabled) {
                                                gestureMode = "seek"
                                                gestureHudKind = "seek"
                                            }
                                        } else if (abs(accumY) > 22f && abs(accumY) > abs(accumX) * 1.25f) {
                                            if (latestVideoPrefs.swipeBrightnessVolumeEnabled) {
                                                gestureMode = if (startX < size.width / 2f) "brightness" else "volume"
                                                gestureHudKind = gestureMode
                                            }
                                        }
                                    }

                                    when (gestureMode) {
                                        "pan" -> {
                                            val maxPanX = (size.width * (zoomScale - 1f)) / 2f
                                            val maxPanY = (size.height * (zoomScale - 1f)) / 2f
                                            panOffset = Offset(
                                                (panOffset.x + dx).coerceIn(-maxPanX, maxPanX),
                                                (panOffset.y + dy).coerceIn(-maxPanY, maxPanY)
                                            )
                                            change.consume()
                                        }
                                        "seek" -> {
                                            change.consume()
                                            val deltaMs = ((accumX / size.width.coerceAtLeast(1)) * 90_000f).toLong()
                                            val maxDur = if (durationMs > 0L) durationMs else Long.MAX_VALUE
                                            pendingSeekMs = (startPosMs + deltaMs).coerceIn(0L, maxDur)
                                            val sign = if (deltaMs >= 0) "+" else "−"
                                            gestureHudLabel = "$sign${formatDuration(abs(deltaMs))}  →  ${formatDuration(pendingSeekMs)}"
                                        }
                                        "brightness" -> {
                                            change.consume()
                                            val next = (startBright - accumY / (size.height * 0.65f)).coerceIn(0.02f, 1.0f)
                                            activity?.let { act ->
                                                val lp = act.window.attributes
                                                lp.screenBrightness = next
                                                act.window.attributes = lp
                                            }
                                            gestureHudLevel = next
                                            gestureHudLabel = "${(next * 100).roundToInt()}%"
                                        }
                                        "volume" -> {
                                            change.consume()
                                            val next = (startVol - accumY / (size.height * 0.65f)).coerceIn(0f, 1f)
                                            val vol = (next * maxVolume).roundToInt().coerceIn(0, maxVolume)
                                            audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, vol, 0)
                                            gestureHudLevel = next
                                            gestureHudLabel = "${(next * 100).roundToInt()}%"
                                        }
                                    }
                                }
                            }

                            if (gestureMode == "seek") {
                                exoPlayer.seekTo(pendingSeekMs)
                                positionMs = pendingSeekMs
                            }
                            if (gestureMode != "none" && gestureMode != "pan" && gestureMode != "pinch") {
                                gestureHudLabel = null
                            }
                        }
                    }
            )
        }

        // Gesture HUD Pill
        AnimatedVisibility(
            visible = gestureHudLabel != null && !isInPip,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.Black.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val icon = when (gestureHudKind) {
                        "brightness" -> Icons.Rounded.BrightnessHigh
                        "volume" -> Icons.AutoMirrored.Rounded.VolumeUp
                        else -> if ((gestureHudLabel ?: "").startsWith("+")) Icons.Rounded.FastForward else Icons.Rounded.FastRewind
                    }
                    Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    if (gestureHudKind != "seek") {
                        Box(
                            modifier = Modifier
                                .width(110.dp)
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.25f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(gestureHudLevel.coerceIn(0f, 1f))
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(p.primary)
                            )
                        }
                    }
                    Text(gestureHudLabel ?: "", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Double-tap seek pill
        AnimatedVisibility(
            visible = seekBadgeText != null && !isInPip,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center).padding(bottom = 84.dp)
        ) {
            Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.78f)) {
                Text(seekBadgeText ?: "", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            }
        }

        // Zoom reset badge
        if (zoomScale > 1.05f && !isInPip) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, p.primary.copy(alpha = 0.7f)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 60.dp)
                    .clickable { zoomScale = 1f; panOffset = Offset.Zero }
            ) {
                Text(
                    text = String.format("%.1f×  Reset", zoomScale),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }

        // Controls overlay (hidden in PiP)
        AnimatedVisibility(
            visible = controlsVisible && !isInPip,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            if (isLocked) {
                Box(modifier = Modifier.fillMaxSize()) {
                    IconButton(
                        onClick = { isLocked = false; controlTick++ },
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 18.dp)
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.7f))
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = "Unlock", tint = p.primary)
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.30f))) {
                    // Top bar
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.80f), Color.Transparent)))
                            .statusBarsPadding()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Text(
                            text = videoTitle,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        val vibColor = when {
                            !settings.enabled -> p.textSecondary
                            latestFrame.isTableMuted -> p.secondary
                            sidecarAhap != null -> p.secondary
                            settings.engineMode == HapticEngineMode.HARDWARE_ACCEL -> p.info
                            else -> p.primary
                        }
                        Surface(
                            shape = CircleShape,
                            color = vibColor.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, vibColor.copy(alpha = 0.75f)),
                            modifier = Modifier
                                .padding(end = 2.dp)
                                .clickable {
                                    onSettingsChange(settings.copy(enabled = !settings.enabled))
                                    controlTick++
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Vibration, contentDescription = null, tint = vibColor, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = when {
                                        !settings.enabled -> "OFF"
                                        sidecarAhap != null -> "AHAP"
                                        settings.engineMode == HapticEngineMode.HARDWARE_ACCEL -> "HW"
                                        else -> settings.feel.displayName.split(" ").first().uppercase()
                                    },
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = vibColor
                                )
                            }
                        }

                        IconButton(onClick = onEnterPip) {
                            Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "Picture-in-Picture", tint = Color.White, modifier = Modifier.size(21.dp))
                        }
                        IconButton(onClick = { showHapticsSheet = true }) {
                            Icon(Icons.Rounded.Tune, contentDescription = "Haptics Settings", tint = Color.White)
                        }
                    }

                    // Center controls
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(26.dp)
                    ) {
                        IconButton(
                            onClick = {
                                val t = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                                exoPlayer.seekTo(t); positionMs = t; controlTick++
                            },
                            modifier = Modifier.size(50.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.48f))
                        ) {
                            Icon(Icons.Rounded.Replay10, contentDescription = "Rewind 10s", tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                        IconButton(
                            onClick = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play(); controlTick++ },
                            modifier = Modifier.size(68.dp).clip(CircleShape).background(p.primary.copy(alpha = 0.92f))
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                val t = (exoPlayer.currentPosition + 10_000L).coerceAtMost(if (durationMs > 0L) durationMs else Long.MAX_VALUE)
                                exoPlayer.seekTo(t); positionMs = t; controlTick++
                            },
                            modifier = Modifier.size(50.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.48f))
                        ) {
                            Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10s", tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                    }

                    // Bottom bar
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))))
                            .navigationBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (videoPrefs.showPulseBar && settings.enabled) {
                            HapticTelemetryBars(
                                bars = history,
                                muted = latestFrame.isTableMuted,
                                accent = p.primary,
                                modifier = Modifier.fillMaxWidth().height(16.dp).padding(horizontal = 4.dp)
                            )
                        }

                        CleanSlider(
                            value = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f,
                            onValueChange = { frac ->
                                isScrubbing = true
                                positionMs = (frac * durationMs).toLong()
                                controlTick++
                            },
                            onValueChangeFinished = {
                                exoPlayer.seekTo(positionMs)
                                isScrubbing = false
                                controlTick++
                            },
                            valueRange = 0f..1f,
                            accentColor = p.primary,
                            trackColor = Color.White.copy(alpha = 0.28f),
                            modifier = Modifier.fillMaxWidth().height(26.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${formatDuration(positionMs)} / ${formatDuration(durationMs)}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.weight(1f))

                            IconButton(
                                onClick = {
                                    isMuted = !isMuted
                                    exoPlayer.volume = if (isMuted) 0f else 1f
                                    controlTick++
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = "Mute",
                                    tint = if (isMuted) p.primary else Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    isLooping = !isLooping
                                    exoPlayer.repeatMode = if (isLooping) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                                    controlTick++
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Repeat,
                                    contentDescription = "Loop",
                                    tint = if (isLooping) p.primary else Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = onPickSubtitle, modifier = Modifier.size(34.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.Subtitles,
                                    contentDescription = "Subtitles",
                                    tint = if (subtitleUri != null) p.primary else Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    sleepTimerIdx = (sleepTimerIdx + 1) % SLEEP_TIMER_MINUTES.size
                                    controlTick++
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = "Sleep Timer",
                                    tint = if (sleepTimerIdx > 0) p.secondary else Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = { isLocked = true; controlsVisible = true }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Rounded.LockOpen, contentDescription = "Lock screen", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (sleepRemainingSec > 0) {
                                Text(
                                    text = "Sleep ${sleepRemainingSec / 60}m",
                                    fontSize = 11.sp,
                                    color = p.secondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier.clickable {
                                    speedIndex = (speedIndex + 1) % SPEED_OPTIONS.size
                                    exoPlayer.setPlaybackSpeed(SPEED_OPTIONS[speedIndex])
                                    controlTick++
                                }
                            ) {
                                Text("${SPEED_OPTIONS[speedIndex]}×", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier.clickable {
                                    resizeModeIndex = (resizeModeIndex + 1) % resizeModes.size
                                    zoomScale = 1f
                                    panOffset = Offset.Zero
                                    controlTick++
                                }
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.AspectRatio, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(resizeModes[resizeModeIndex].second, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                            IconButton(
                                onClick = { isLandscape = !isLandscape; controlTick++ },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.ScreenRotation, contentDescription = "Rotate", tint = Color.White, modifier = Modifier.size(19.dp))
                            }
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
            videoPrefs = videoPrefs,
            loadedAhap = sidecarAhap,
            ahapError = ahapError,
            onSettingsChange = onSettingsChange,
            onVideoPrefsChange = onVideoPrefsChange,
            onPickAhap = onPickAhap,
            onClearAhap = onClearAhap,
            onDismiss = { showHapticsSheet = false }
        )
    }
}

private fun buildMediaItem(videoUri: Uri, subtitleUri: Uri?): MediaItem {
    val builder = MediaItem.Builder().setUri(videoUri)
    if (subtitleUri != null) {
        val mime = if (subtitleUri.toString().endsWith(".vtt", ignoreCase = true)) {
            MimeTypes.TEXT_VTT
        } else {
            MimeTypes.APPLICATION_SUBRIP
        }
        val sub = MediaItem.SubtitleConfiguration.Builder(subtitleUri)
            .setMimeType(mime)
            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
            .build()
        builder.setSubtitleConfigurations(listOf(sub))
    }
    return builder.build()
}

@Composable
private fun HapticTelemetryBars(
    bars: List<Float>,
    muted: Boolean,
    accent: Color,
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
            val barH = (size.height * v).coerceAtLeast(2.5f)
            drawRoundRect(
                color = if (muted) Color.White.copy(alpha = 0.25f) else accent.copy(alpha = 0.35f + 0.65f * v),
                topLeft = Offset(i * (barWidth + gap), midY - barH / 2f),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
