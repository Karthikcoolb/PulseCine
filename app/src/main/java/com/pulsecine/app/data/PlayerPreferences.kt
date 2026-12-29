package com.pulsecine.app.data

import android.content.Context
import com.pulsecine.app.dsp.HapticMode
import com.pulsecine.app.dsp.HapticSettings
import org.json.JSONArray

data class RecentPlayback(
    val uriString: String,
    val title: String,
    val positionMs: Long,
    val durationMs: Long
)

/**
 * Lightweight SharedPreferences store for haptic settings, continue-watching state,
 * grid/list preference, and recent stream URLs.
 */
class PlayerPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("pulsecine_prefs", Context.MODE_PRIVATE)

    fun loadSettings(): HapticSettings {
        val modeName = prefs.getString("haptic_mode", HapticMode.F1_RACING.name)
        val mode = HapticMode.entries.firstOrNull { it.name == modeName } ?: HapticMode.F1_RACING
        return HapticSettings(
            enabled = prefs.getBoolean("haptic_enabled", true),
            mode = mode,
            intensity = prefs.getFloat("haptic_intensity", 0.85f).coerceIn(0.2f, 1.0f),
            bluetoothDelayMs = prefs.getInt("bt_delay_ms", 0).coerceIn(0, 400),
            speechSuppression = prefs.getBoolean("speech_suppression", mode.defaultSpeechSuppression),
            tableAutoMute = prefs.getBoolean("table_auto_mute", true)
        )
    }

    fun saveSettings(s: HapticSettings) {
        prefs.edit()
            .putBoolean("haptic_enabled", s.enabled)
            .putString("haptic_mode", s.mode.name)
            .putFloat("haptic_intensity", s.intensity)
            .putInt("bt_delay_ms", s.bluetoothDelayMs)
            .putBoolean("speech_suppression", s.speechSuppression)
            .putBoolean("table_auto_mute", s.tableAutoMute)
            .apply()
    }

    fun isGridView(): Boolean = prefs.getBoolean("is_grid_view", false)

    fun setGridView(grid: Boolean) {
        prefs.edit().putBoolean("is_grid_view", grid).apply()
    }

    fun loadShowPulseBar(): Boolean = prefs.getBoolean("show_pulse_bar", true)

    fun saveShowPulseBar(show: Boolean) {
        prefs.edit().putBoolean("show_pulse_bar", show).apply()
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
        val recent = loadRecentPlayback() ?: return 0L
        if (recent.uriString != uriString) return 0L
        // Don't resume if practically finished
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
