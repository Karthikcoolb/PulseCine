package com.pulsecine.app.haptics

import android.content.Context
import android.net.Uri
import org.json.JSONObject

data class AhapEvent(
    val timeMs: Long,
    val durationMs: Long,
    val intensity: Float,
    val sharpness: Float,
    val isTransient: Boolean
)

/**
 * Parses Apple Haptic and Audio Pattern (.ahap) JSON tracks so sidecar tracks
 * authored for Apple TV / Core Haptics can play back in sync with ExoPlayer on Android.
 */
class SidecarAhapTrack(
    val name: String,
    val events: List<AhapEvent>
) {
    private var cursor = 0

    fun resetTo(positionMs: Long) {
        // Binary search or simple scan to first event at or after positionMs
        var i = 0
        while (i < events.size && events[i].timeMs + 25L < positionMs) {
            i++
        }
        cursor = i
    }

    fun collectDueEvents(positionMs: Long): List<AhapEvent> {
        if (cursor >= events.size) return emptyList()
        val due = mutableListOf<AhapEvent>()
        while (cursor < events.size && events[cursor].timeMs <= positionMs + 18L) {
            val ev = events[cursor]
            cursor++
            if (positionMs - ev.timeMs < 140L) {
                due.add(ev)
            }
        }
        return due
    }

    companion object {
        fun parseFromUri(context: Context, uri: Uri, displayName: String): Result<SidecarAhapTrack> {
            return runCatching {
                val jsonText = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader()
                    ?.use { it.readText() }
                    ?: error("Could not read file")

                val root = JSONObject(jsonText)
                val pattern = root.getJSONArray("Pattern")
                val parsed = mutableListOf<AhapEvent>()

                for (i in 0 until pattern.length()) {
                    val item = pattern.getJSONObject(i)
                    val evObj = item.optJSONObject("Event") ?: continue
                    val type = evObj.optString("EventType", "")
                    val isTransient = type == "HapticTransient"
                    val isContinuous = type == "HapticContinuous"
                    if (!isTransient && !isContinuous) continue

                    val timeSec = evObj.optDouble("Time", 0.0)
                    val durationSec = if (isContinuous) evObj.optDouble("EventDuration", 0.12) else 0.035

                    var intensity = 0.7f
                    var sharpness = 0.5f
                    val params = evObj.optJSONArray("EventParameters")
                    if (params != null) {
                        for (j in 0 until params.length()) {
                            val p = params.getJSONObject(j)
                            when (p.optString("ParameterID")) {
                                "HapticIntensity" -> intensity = p.optDouble("ParameterValue", 0.7).toFloat()
                                "HapticSharpness" -> sharpness = p.optDouble("ParameterValue", 0.5).toFloat()
                            }
                        }
                    }

                    parsed.add(
                        AhapEvent(
                            timeMs = (timeSec * 1000.0).toLong().coerceAtLeast(0L),
                            durationMs = (durationSec * 1000.0).toLong().coerceIn(25L, 4000L),
                            intensity = intensity.coerceIn(0f, 1f),
                            sharpness = sharpness.coerceIn(0f, 1f),
                            isTransient = isTransient
                        )
                    )
                }

                if (parsed.isEmpty()) {
                    error("No HapticTransient or HapticContinuous events found in .ahap")
                }

                SidecarAhapTrack(
                    name = displayName,
                    events = parsed.sortedBy { it.timeMs }
                )
            }
        }
    }
}
