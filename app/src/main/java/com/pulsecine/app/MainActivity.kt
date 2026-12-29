package com.pulsecine.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.pulsecine.app.dsp.HapticSettings
import com.pulsecine.app.haptics.SidecarAhapTrack
import com.pulsecine.app.haptics.TieredHapticEngine
import com.pulsecine.app.ui.HomeScreen
import com.pulsecine.app.ui.PulseCineTheme
import com.pulsecine.app.ui.VideoPlayerScreen

class MainActivity : ComponentActivity() {

    private lateinit var hapticEngine: TieredHapticEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hapticEngine = TieredHapticEngine(this)

        val incomingVideoUri: Uri? = if (intent?.action == Intent.ACTION_VIEW) intent.data else null

        setContent {
            PulseCineTheme {
                var settings by remember { mutableStateOf(HapticSettings()) }
                var activeVideoUri by remember { mutableStateOf(incomingVideoUri) }
                var loadedAhap by remember { mutableStateOf<SidecarAhapTrack?>(null) }
                var ahapError by remember { mutableStateOf<String?>(null) }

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
                        activeVideoUri = uri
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

                DisposableEffect(Unit) {
                    onDispose {
                        // Released cleanly in Activity.onDestroy()
                    }
                }

                val currentVideo = activeVideoUri
                if (currentVideo == null) {
                    HomeScreen(
                        capability = hapticEngine.capability,
                        settings = settings,
                        loadedAhap = loadedAhap,
                        ahapError = ahapError,
                        onSettingsChange = { settings = it },
                        onPickVideo = { videoPicker.launch(arrayOf("video/*")) },
                        onOpenUrl = { url -> activeVideoUri = Uri.parse(url) },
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
                        videoUri = currentVideo,
                        hapticEngine = hapticEngine,
                        sidecarAhap = loadedAhap,
                        settings = settings,
                        onSettingsChange = { settings = it },
                        onBack = { activeVideoUri = null }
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
