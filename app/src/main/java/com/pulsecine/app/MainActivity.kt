package com.pulsecine.app

import android.Manifest
import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.pulsecine.app.data.PlayerPreferences
import com.pulsecine.app.data.VideoItem
import com.pulsecine.app.data.VideoRepository
import com.pulsecine.app.haptics.SidecarAhapTrack
import com.pulsecine.app.haptics.TieredHapticEngine
import com.pulsecine.app.ui.HomeScreen
import com.pulsecine.app.ui.RumblexTheme
import com.pulsecine.app.ui.VideoPlayerScreen
import kotlinx.coroutines.launch

private data class ActiveVideo(val uri: Uri, val title: String, val startPositionMs: Long)

class MainActivity : ComponentActivity() {

    private lateinit var hapticEngine: TieredHapticEngine
    private lateinit var prefs: PlayerPreferences

    private var isVideoActive = false
    private var isVideoPlaying = false
    private val inPipState = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hapticEngine = TieredHapticEngine(this)
        prefs = PlayerPreferences(this)

        val incomingUri: Uri? = if (intent?.action == Intent.ACTION_VIEW) intent.data else null
        val incomingVideo = incomingUri?.let { uri ->
            ActiveVideo(
                uri = uri,
                title = resolveDisplayName(uri)?.substringBeforeLast('.') ?: "Video",
                startPositionMs = prefs.loadSavedPosition(uri.toString())
            )
        }

        val mediaPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_VIDEO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        setContent {
            var themeId by remember { mutableStateOf(prefs.loadTheme()) }
            var settings by remember { mutableStateOf(prefs.loadSettings()) }
            var videoPrefs by remember { mutableStateOf(prefs.loadVideoPrefs()) }
            var isGridView by remember { mutableStateOf(prefs.isGridView()) }
            var recentPlayback by remember { mutableStateOf(prefs.loadRecentPlayback()) }
            var recentStreams by remember { mutableStateOf(prefs.loadRecentStreams()) }

            val scope = rememberCoroutineScope()
            var hasMediaPermission by remember {
                mutableStateOf(
                    ContextCompat.checkSelfPermission(this@MainActivity, mediaPermission) ==
                        PackageManager.PERMISSION_GRANTED
                )
            }
            var deviceVideos by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
            val folders = remember(deviceVideos) { VideoRepository.groupByFolder(deviceVideos) }

            var activeVideo by remember { mutableStateOf(incomingVideo) }
            var subtitleUri by remember { mutableStateOf<Uri?>(null) }
            var loadedAhap by remember { mutableStateOf<SidecarAhapTrack?>(null) }
            var ahapError by remember { mutableStateOf<String?>(null) }
            val isInPip by inPipState

            LaunchedEffect(activeVideo) {
                isVideoActive = activeVideo != null
            }

            fun refreshLibrary() {
                scope.launch { deviceVideos = VideoRepository.loadDeviceVideos(this@MainActivity) }
            }

            LaunchedEffect(hasMediaPermission) {
                if (hasMediaPermission) refreshLibrary()
            }

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                hasMediaPermission = granted
                if (granted) refreshLibrary()
            }

            val videoPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    try {
                        contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    } catch (_: Throwable) {
                    }
                    subtitleUri = null
                    val title = resolveDisplayName(uri)?.substringBeforeLast('.') ?: "Video"
                    activeVideo = ActiveVideo(uri, title, prefs.loadSavedPosition(uri.toString()))
                }
            }

            val subtitlePicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) subtitleUri = uri
            }

            val ahapPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    val name = resolveDisplayName(uri) ?: "track.ahap"
                    SidecarAhapTrack.parseFromUri(this@MainActivity, uri, name)
                        .onSuccess { loadedAhap = it; ahapError = null }
                        .onFailure { err -> loadedAhap = null; ahapError = "Could not load .ahap: ${err.message}" }
                }
            }

            RumblexTheme(themeId = themeId) {
                val current = activeVideo
                if (current == null) {
                    HomeScreen(
                        videos = deviceVideos,
                        folders = folders,
                        hasMediaPermission = hasMediaPermission,
                        isGridView = isGridView,
                        recentPlayback = recentPlayback,
                        recentStreams = recentStreams,
                        themeId = themeId,
                        capability = hapticEngine.capability,
                        settings = settings,
                        videoPrefs = videoPrefs,
                        loadedAhap = loadedAhap,
                        ahapError = ahapError,
                        onRequestPermission = { permissionLauncher.launch(mediaPermission) },
                        onToggleGridView = { grid -> isGridView = grid; prefs.setGridView(grid) },
                        onPlayVideo = { uri, title ->
                            subtitleUri = null
                            activeVideo = ActiveVideo(uri, title, prefs.loadSavedPosition(uri.toString()))
                        },
                        onPickFile = { videoPicker.launch(arrayOf("video/*")) },
                        onOpenStreamUrl = { url ->
                            prefs.addRecentStream(url)
                            recentStreams = prefs.loadRecentStreams()
                            subtitleUri = null
                            val label = url.substringAfterLast('/').substringBefore('?').ifBlank { "Stream" }
                            activeVideo = ActiveVideo(Uri.parse(url), label, 0L)
                        },
                        onRemoveStreamUrl = { url ->
                            prefs.removeRecentStream(url)
                            recentStreams = prefs.loadRecentStreams()
                        },
                        onThemeChange = { id -> themeId = id; prefs.saveTheme(id) },
                        onSettingsChange = { updated -> settings = updated; prefs.saveSettings(updated) },
                        onVideoPrefsChange = { vp -> videoPrefs = vp; prefs.saveVideoPrefs(vp) },
                        onPickAhap = { ahapPicker.launch(arrayOf("*/*")) },
                        onClearAhap = { loadedAhap = null; ahapError = null },
                        onDemoF1 = { hapticEngine.playDemoF1Rev() },
                        onDemoExplosion = { hapticEngine.playDemoExplosion() },
                        onDemoPitStop = { hapticEngine.playDemoPitStop() },
                        onDemoHeartbeat = { hapticEngine.playDemoHeartbeat() }
                    )
                } else {
                    VideoPlayerScreen(
                        videoUri = current.uri,
                        videoTitle = current.title,
                        initialPositionMs = current.startPositionMs,
                        subtitleUri = subtitleUri,
                        isInPip = isInPip,
                        capability = hapticEngine.capability,
                        hapticEngine = hapticEngine,
                        sidecarAhap = loadedAhap,
                        ahapError = ahapError,
                        settings = settings,
                        videoPrefs = videoPrefs,
                        onSettingsChange = { updated -> settings = updated; prefs.saveSettings(updated) },
                        onVideoPrefsChange = { vp -> videoPrefs = vp; prefs.saveVideoPrefs(vp) },
                        onPickAhap = { ahapPicker.launch(arrayOf("*/*")) },
                        onClearAhap = { loadedAhap = null; ahapError = null },
                        onPickSubtitle = { subtitlePicker.launch(arrayOf("*/*")) },
                        onEnterPip = { enterPipIfSupported() },
                        onPlayingStateChange = { playing -> isVideoPlaying = playing },
                        onSaveProgress = { pos, dur ->
                            prefs.saveRecentPlayback(current.uri.toString(), current.title, pos, dur)
                            recentPlayback = prefs.loadRecentPlayback()
                        },
                        onBack = {
                            activeVideo = null
                            subtitleUri = null
                            recentPlayback = prefs.loadRecentPlayback()
                        }
                    )
                }
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (isVideoActive && isVideoPlaying && prefs.loadVideoPrefs().autoPip) {
            enterPipIfSupported()
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        inPipState.value = isInPictureInPictureMode
    }

    private fun enterPipIfSupported() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
                enterPictureInPictureMode(params)
            } catch (_: Throwable) {
            }
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return try {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
        } catch (_: Throwable) {
            null
        }
    }

    override fun onDestroy() {
        if (::hapticEngine.isInitialized) hapticEngine.release()
        super.onDestroy()
    }
}
