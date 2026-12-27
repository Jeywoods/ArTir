package com.example.artir

import android.content.SharedPreferences
import androidx.core.content.edit

const val MIN_DURATION_SEC = 10
const val MAX_DURATION_SEC = 300
const val MIN_INTERVAL_TENTHS = 2
const val MAX_INTERVAL_TENTHS = 50

data class Settings(
    val durationSec: Int = 60,
    val spawnIntervalSec: Float = 0.8f
)

fun loadSettings(prefs: SharedPreferences) = Settings(
    durationSec = prefs.getInt("duration_sec", 60).coerceIn(MIN_DURATION_SEC, MAX_DURATION_SEC),
    spawnIntervalSec = prefs.getFloat("spawn_interval_sec", 0.8f)
        .coerceIn(MIN_INTERVAL_TENTHS / 10f, MAX_INTERVAL_TENTHS / 10f)
)

fun saveSettings(prefs: SharedPreferences, settings: Settings) {
    prefs.edit {
        putInt("duration_sec", settings.durationSec)
        putFloat("spawn_interval_sec", settings.spawnIntervalSec)
    }
}
