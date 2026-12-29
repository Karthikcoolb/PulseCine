package com.pulsecine.app.data

import android.content.Context
import com.pulsecine.app.dsp.HapticEngineMode
import com.pulsecine.app.dsp.HapticFeel
import com.pulsecine.app.dsp.HapticMode
import com.pulsecine.app.dsp.HapticSettings
import com.pulsecine.app.ui.AppThemeId
import org.json.JSONArray

data class RecentPlayback(
    val uriString: String,
    val title: String,
    val positionMs: Long,
    val durationMs: Long
)

data class VideoPreferences(
    val autoPip: Boolean = true,
    val resumePlayback: Boolean = true,
    val swipeSeekEnabled: Boolean = true,
    val swipeBrightnessVolumeEnabled: Boolean = true,
    val pinchZoomEnabled: Boolean = true,
    val loopByDefault: Boolean = false,
    val preferSoftwareDecoder: Boolean = false,
    val showPulseBar: Boolean = false // Clean minimal player by default
)

class PlayerPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("rumblex_prefs", Context.MODE_PRIVATE)

    fun loadTheme(): AppThemeId {
        val raw = prefs.getString("app_theme", AppThemeId.OBSIDIAN_RED.name)
        return AppThemeId.entries.firstOrNull { it.name == raw } ?: AppThemeId.OBSIDIAN_RED
    }

    fun saveTheme(id: AppThemeId) {
        prefs.edit().putString("app_theme", id.name).apply()
    }

    fun loadSettings(): HapticSettings {
        val feelName = prefs.getString("haptic_feel", HapticFeel.PUNCHY_ONLY.name)
        val feel = HapticFeel.entries.firstOrNull { it.name == feelName } ?: HapticFeel.PUNCHY_ONLY
        val engineName = prefs.getString("haptic_engine", HapticEngineMode.SMART_DSP.name)
        val engine = HapticEngineMode.entries.firstOrNull { it.name == engineName } ?: HapticEngineMode.SMART_DSP
        val modeName = prefs.getString("haptic_mode", HapticMode.CINEMA.name)
        val mode = HapticMode.entries.firstOrNull { it.name == modeName } ?: HapticMode.CINEMA
        return HapticSettings(
            enabled = prefs.getBoolean("haptic_enabled", true),
            feel = feel,
            engineMode = engine,
            mode = mode,
            intensity = prefs.getFloat("haptic_intensity", 0.80f).coerceIn(0.2f, 1.0f),
            sensitivity = prefs.getFloat("haptic_sensitivity", 0.45f).coerceIn(0f, 1f),
            bluetoothDelayMs = prefs.getInt("bt_delay_ms", 0).coerceIn(0, 400),
            speechSuppression = prefs.getBoolean("speech_suppression", true),
            tableAutoMute = prefs.getBoolean("table_auto_mute", true)
        )
    }

    fun saveSettings(s: HapticSettings) {
        prefs.edit()
            .putBoolean("haptic_enabled", s.enabled)
            .putString("haptic_feel", s.feel.name)
            .putString("haptic_engine", s.engineMode.name)
            .putString("haptic_mode", s.mode.name)
            .putFloat("haptic_intensity", s.intensity)
            .putFloat("haptic_sensitivity", s.sensitivity)
            .putInt("bt_delay_ms", s.bluetoothDelayMs)
            .putBoolean("speech_suppression", s.speechSuppression)
            .putBoolean("table_auto_mute", s.tableAutoMute)
            .apply()
    }

    fun loadVideoPrefs(): VideoPreferences = VideoPreferences(
        autoPip = prefs.getBoolean("auto_pip", true),
        resumePlayback = prefs.getBoolean("resume_playback", true),
        swipeSeekEnabled = prefs.getBoolean("swipe_seek", true),
        swipeBrightnessVolumeEnabled = prefs.getBoolean("swipe_bv", true),
        pinchZoomEnabled = prefs.getBoolean("pinch_zoom", true),
        loopByDefault = prefs.getBoolean("loop_default", false),
        preferSoftwareDecoder = prefs.getBoolean("prefer_sw_decoder", false),
        showPulseBar = prefs.getBoolean("show_pulse_bar", false)
    )

    fun saveVideoPrefs(v: VideoPreferences) {
        prefs.edit()
            .putBoolean("auto_pip", v.autoPip)
            .putBoolean("resume_playback", v.resumePlayback)
            .putBoolean("swipe_seek", v.swipeSeekEnabled)
            .putBoolean("swipe_bv", v.swipeBrightnessVolumeEnabled)
            .putBoolean("pinch_zoom", v.pinchZoomEnabled)
            .putBoolean("loop_default", v.loopByDefault)
            .putBoolean("prefer_sw_decoder", v.preferSoftwareDecoder)
            .putBoolean("show_pulse_bar", v.showPulseBar)
            .apply()
    }

    fun isGridView(): Boolean = prefs.getBoolean("is_grid_view", false)

    fun setGridView(grid: Boolean) {
        prefs.edit().putBoolean("is_grid_view", grid).apply()
    }

    fun saveRecentPlayback(uriString: String, title: String, positionMs: Long, durationMs: Long) {
        prefs.edit()
            .putString("recent_uri", uriString)
            .putString("recent_title", title)
            .putLong("recent_pos", positionMs.coerceAtLeast(0L))
            .putLong("recent_dur", durationMs.coerceAtLeast(0L))
            .apply()
    }

    fun loadRecentPlayback(): RecentPlayback? {
        val uri = prefs.getString("recent_uri", null) ?: return null
        val title = prefs.getString("recent_title", null) ?: "Last Video"
        val pos = prefs.getLong("recent_pos", 0L)
        val dur = prefs.getLong("recent_dur", 0L)
        return RecentPlayback(uri, title, pos, dur)
    }

    fun loadSavedPosition(uriString: String): Long {
        if (!loadVideoPrefs().resumePlayback) return 0L
        val recent = loadRecentPlayback() ?: return 0L
        if (recent.uriString != uriString) return 0L
        return if (recent.durationMs > 0L && recent.positionMs < recent.durationMs - 5_000L) {
            recent.positionMs
        } else {
            0L
        }
    }

    fun loadRecentStreams(): List<String> {
        val raw = prefs.getString("recent_streams", "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optString(i)?.takeIf { it.isNotBlank() }?.let(::add)
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun addRecentStream(url: String) {
        val updated = (listOf(url.trim()) + loadRecentStreams().filterNot { it == url.trim() }).take(8)
        val arr = JSONArray()
        updated.forEach { arr.put(it) }
        prefs.edit().putString("recent_streams", arr.toString()).apply()
    }

    fun removeRecentStream(url: String) {
        val updated = loadRecentStreams().filterNot { it == url }
        val arr = JSONArray()
        updated.forEach { arr.put(it) }
        prefs.edit().putString("recent_streams", arr.toString()).apply()
    }
}
