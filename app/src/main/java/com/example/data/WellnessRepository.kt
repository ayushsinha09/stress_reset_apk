package com.example.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Private on-device persistence for stress check-ins and user preferences.
 * Zero network calls, zero accounts required.
 */
class WellnessRepository(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadLastScene(): SanctuaryScene =
        SanctuaryScene.fromId(prefs.getString(KEY_LAST_SCENE, SanctuaryScene.RIVERSIDE.id))

    fun saveLastScene(scene: SanctuaryScene) {
        prefs.edit().putString(KEY_LAST_SCENE, scene.id).apply()
    }

    fun loadLastStress(): Int =
        prefs.getInt(KEY_LAST_STRESS, 7).coerceIn(1, 10)

    fun saveLastStress(level: Int) {
        prefs.edit().putInt(KEY_LAST_STRESS, level.coerceIn(1, 10)).apply()
    }

    fun loadHapticsEnabled(): Boolean =
        prefs.getBoolean(KEY_HAPTICS, true)

    fun saveHapticsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTICS, enabled).apply()
    }

    fun loadHistory(): List<CheckInRecord> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        CheckInRecord(
                            timestampMillis = obj.optLong("ts", 0L),
                            stressScore = obj.optInt("score", 5).coerceIn(1, 10),
                            sceneId = obj.optString("scene", SanctuaryScene.RIVERSIDE.id),
                            sessionMinutes = obj.optInt("mins", 0),
                            isAfterSession = obj.optBoolean("after", false),
                        )
                    )
                }
            }.sortedByDescending { it.timestampMillis }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun addRecord(record: CheckInRecord): List<CheckInRecord> {
        val updated = (listOf(record) + loadHistory()).take(MAX_RECORDS)
        val array = JSONArray()
        updated.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("ts", item.timestampMillis)
                    put("score", item.stressScore)
                    put("scene", item.sceneId)
                    put("mins", item.sessionMinutes)
                    put("after", item.isAfterSession)
                }
            )
        }
        prefs.edit().putString(KEY_HISTORY, array.toString()).apply()
        return updated
    }

    fun clearHistory() {
        prefs.edit().remove(KEY_HISTORY).apply()
    }

    fun loadMixerLevels(): FloatArray {
        val defaults = floatArrayOf(0.55f, 0.25f, 0f, 0f, 0f, 0.35f)
        val raw = prefs.getString(KEY_MIXER_LEVELS, null) ?: return defaults
        return try {
            val parts = raw.split(",")
            if (parts.size != defaults.size) defaults
            else FloatArray(defaults.size) { idx -> parts[idx].toFloatOrNull()?.coerceIn(0f, 1f) ?: defaults[idx] }
        } catch (_: Exception) {
            defaults
        }
    }

    fun saveMixerLevels(levels: FloatArray) {
        val encoded = levels.joinToString(",") { String.format(java.util.Locale.US, "%.2f", it.coerceIn(0f, 1f)) }
        prefs.edit().putString(KEY_MIXER_LEVELS, encoded).apply()
    }

    companion object {
        private const val PREFS_NAME = "stress_reset_wellness"
        private const val KEY_LAST_SCENE = "last_scene"
        private const val KEY_LAST_STRESS = "last_stress"
        private const val KEY_HAPTICS = "haptics_enabled"
        private const val KEY_HISTORY = "checkin_history"
        private const val KEY_MIXER_LEVELS = "mixer_levels"
        private const val MAX_RECORDS = 40
    }
}
