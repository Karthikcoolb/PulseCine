package com.pulsecine.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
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
import com.pulsecine.app.ui.PulseCineTheme
import com.pulsecine.app.ui.VideoPlayerScreen
import kotlinx.coroutines.launch

private data class ActiveVideo(val uri: Uri, val title: String, val startPositionMs: Long)

class MainActivity : ComponentActivity() {

    private lateinit var hapticEngine: TieredHapticEngine
    private lateinit var prefs: PlayerPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hapticEngine = TieredHapticEngine(this)
        prefs = PlayerPreferences(this)

        val incomingUri: Uri? = if (intent?.action == Intent.ACTION_VIEW) intent.data else null
        val incomingVideo = incomingUri?.let { uri ->
            ActiveVideo(
                uri = uri,
                title = resolveDisplayName(uri) ?: "Video",
                startPositionMs = prefs.loadSavedPosition(uri.toString())
            )
        }

        val mediaPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_VIDEO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        setContent {
            PulseCineTheme {
                val scope = rememberCoroutineScope()

                var settings by remember { mutableStateOf(prefs.loadSettings()) }
                var showPulseBar by remember { mutableStateOf(prefs.loadShowPulseBar()) }
                var isGridView by remember { mutableStateOf(prefs.isGridView()) }
                var recentPlayback by remember { mutableStateOf(prefs.loadRecentPlayback()) }
                var recentStreams by remember { mutableStateOf(prefs.loadRecentStreams()) }

                var hasMediaPermission by remember {
                    mutableStateOf(
                        ContextCompat.checkSelfPermission(
                            this@MainActivity,
                            mediaPermission
                        ) == PackageManager.PERMISSION_GRANTED
                    )
                }
                var deviceVideos by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
                val folders = remember(deviceVideos) { VideoRepository.groupByFolder(deviceVideos) }

                var activeVideo by remember { mutableStateOf(incomingVideo) }
                var loadedAhap by remember { mutableStateOf<SidecarAhapTrack?>(null) }
                var ahapError by remember { mutableStateOf<String?>(null) }

                fun refreshLibrary() {
                    scope.launch {
                        deviceVideos = VideoRepository.loadDeviceVideos(this@MainActivity)
                    }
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
                            contentResolver.takePersistableUriPermission(
                                uri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                            )
                        } catch (_: Throwable) {
                            // Some providers don't support persistable grants
                        }
                        val title = resolveDisplayName(uri)?.substringBeforeLast('.') ?: "Video"
                        activeVideo = ActiveVideo(
                            uri = uri,
                            title = title,
                            startPositionMs = prefs.loadSavedPosition(uri.toString())
                        )
                    }
                }

                val ahapPicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) {
                        val name = resolveDisplayName(uri) ?: "track.ahap"
                        val result = SidecarAhapTrack.parseFromUri(this@MainActivity, uri, name)
                        result.onSuccess {
                            loadedAhap = it
                            ahapError = null
                        }.onFailure { err ->
                            loadedAhap = null
                            ahapError = "Could not load .ahap: ${err.message}"
                        }
                    }
                }

                val current = activeVideo
                if (current == null) {
                    HomeScreen(
                        videos = deviceVideos,
                        folders = folders,
                        hasMediaPermission = hasMediaPermission,
                        isGridView = isGridView,
                        recentPlayback = recentPlayback,
                        recentStreams = recentStreams,
                        capability = hapticEngine.capability,
                        settings = settings,
                        showPulseBar = showPulseBar,
                        loadedAhap = loadedAhap,
                        ahapError = ahapError,
                        onRequestPermission = { permissionLauncher.launch(mediaPermission) },
                        onToggleGridView = { grid ->
                            isGridView = grid
                            prefs.setGridView(grid)
                        },
                        onPlayVideo = { uri, title ->
                            activeVideo = ActiveVideo(
                                uri = uri,
                                title = title,
                                startPositionMs = prefs.loadSavedPosition(uri.toString())
                            )
                        },
                        onPickFile = { videoPicker.launch(arrayOf("video/*")) },
                        onOpenStreamUrl = { url ->
                            prefs.addRecentStream(url)
                            recentStreams = prefs.loadRecentStreams()
                            val label = url.substringAfterLast('/').substringBefore('?').ifBlank { "Stream" }
                            activeVideo = ActiveVideo(
                                uri = Uri.parse(url),
                                title = label,
                                startPositionMs = 0L
                            )
                        },
                        onRemoveStreamUrl = { url ->
                            prefs.removeRecentStream(url)
                            recentStreams = prefs.loadRecentStreams()
                        },
                        onSettingsChange = { updated ->
                            settings = updated
                            prefs.saveSettings(updated)
                        },
                        onShowPulseBarChange = { show ->
                            showPulseBar = show
                            prefs.saveShowPulseBar(show)
                        },
                        onPickAhap = { ahapPicker.launch(arrayOf("*/*")) },
                        onClearAhap = {
                            loadedAhap = null
                            ahapError = null
                        },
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
                        capability = hapticEngine.capability,
                        hapticEngine = hapticEngine,
                        sidecarAhap = loadedAhap,
                        ahapError = ahapError,
                        settings = settings,
                        showPulseBar = showPulseBar,
                        onSettingsChange = { updated ->
                            settings = updated
                            prefs.saveSettings(updated)
                        },
                        onShowPulseBarChange = { show ->
                            showPulseBar = show
                            prefs.saveShowPulseBar(show)
                        },
                        onPickAhap = { ahapPicker.launch(arrayOf("*/*")) },
                        onClearAhap = {
                            loadedAhap = null
                            ahapError = null
                        },
                        onSaveProgress = { pos, dur ->
                            prefs.saveRecentPlayback(current.uri.toString(), current.title, pos, dur)
                            recentPlayback = prefs.loadRecentPlayback()
                        },
                        onBack = {
                            activeVideo = null
                            recentPlayback = prefs.loadRecentPlayback()
                        }
                    )
                }
            }
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return try {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        } catch (_: Throwable) {
            null
        }
    }

    override fun onDestroy() {
        if (::hapticEngine.isInitialized) {
            hapticEngine.release()
        }
        super.onDestroy()
    }
}
