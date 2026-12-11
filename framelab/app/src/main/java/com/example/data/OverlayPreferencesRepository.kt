package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.telemetry.OverlayConfig
import com.example.telemetry.OverlayLayoutMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.overlayDataStore: DataStore<Preferences> by preferencesDataStore(name = "overlay_config")

class OverlayPreferencesRepository(private val context: Context) {

    private object Keys {
        val LAYOUT_MODE = stringPreferencesKey("layout_mode")
        val OPACITY = floatPreferencesKey("opacity")
        val SCALE = floatPreferencesKey("scale")
        val SAMPLE_INTERVAL_MS = longPreferencesKey("sample_interval_ms")
        val SHOW_FPS = booleanPreferencesKey("show_fps")
        val SHOW_FRAME_TIME = booleanPreferencesKey("show_frame_time")
        val SHOW_TEMP = booleanPreferencesKey("show_temp")
        val SHOW_CPU = booleanPreferencesKey("show_cpu")
        val SHOW_GPU = booleanPreferencesKey("show_gpu")
        val SHOW_RAM = booleanPreferencesKey("show_ram")
        val SHOW_POWER = booleanPreferencesKey("show_power")
        val SHOW_SPARKLINE = booleanPreferencesKey("show_sparkline")
        val TARGET_FPS = intPreferencesKey("target_fps")
        val LOCK_POSITION = booleanPreferencesKey("lock_position")
        val GAME_NAME = stringPreferencesKey("selected_game_name")
    }

    val overlayConfigFlow: Flow<OverlayConfig> = context.overlayDataStore.data.map { prefs ->
        val modeName = prefs[Keys.LAYOUT_MODE] ?: OverlayLayoutMode.STANDARD.name
        val mode = runCatching { OverlayLayoutMode.valueOf(modeName) }
            .getOrDefault(OverlayLayoutMode.STANDARD)
        OverlayConfig(
            layoutMode = mode,
            opacity = (prefs[Keys.OPACITY] ?: 0.88f).coerceIn(0.35f, 1.0f),
            scale = (prefs[Keys.SCALE] ?: 1.0f).coerceIn(0.80f, 1.25f),
            sampleIntervalMs = (prefs[Keys.SAMPLE_INTERVAL_MS] ?: 1000L).coerceIn(500L, 2000L),
            showFps = prefs[Keys.SHOW_FPS] ?: true,
            showFrameTime = prefs[Keys.SHOW_FRAME_TIME] ?: true,
            showTemp = prefs[Keys.SHOW_TEMP] ?: true,
            showCpu = prefs[Keys.SHOW_CPU] ?: true,
            showGpu = prefs[Keys.SHOW_GPU] ?: true,
            showRam = prefs[Keys.SHOW_RAM] ?: true,
            showPower = prefs[Keys.SHOW_POWER] ?: false,
            showSparkline = prefs[Keys.SHOW_SPARKLINE] ?: true,
            targetFps = prefs[Keys.TARGET_FPS] ?: 60,
            lockPosition = prefs[Keys.LOCK_POSITION] ?: false,
        )
    }

    val selectedGameNameFlow: Flow<String> = context.overlayDataStore.data.map { prefs ->
        prefs[Keys.GAME_NAME] ?: "原神"
    }

    suspend fun updateConfig(transform: (OverlayConfig) -> OverlayConfig) {
        context.overlayDataStore.edit { prefs ->
            val currentMode = runCatching {
                OverlayLayoutMode.valueOf(prefs[Keys.LAYOUT_MODE] ?: OverlayLayoutMode.STANDARD.name)
            }.getOrDefault(OverlayLayoutMode.STANDARD)
            val current = OverlayConfig(
                layoutMode = currentMode,
                opacity = prefs[Keys.OPACITY] ?: 0.88f,
                scale = prefs[Keys.SCALE] ?: 1.0f,
                sampleIntervalMs = prefs[Keys.SAMPLE_INTERVAL_MS] ?: 1000L,
                showFps = prefs[Keys.SHOW_FPS] ?: true,
                showFrameTime = prefs[Keys.SHOW_FRAME_TIME] ?: true,
                showTemp = prefs[Keys.SHOW_TEMP] ?: true,
                showCpu = prefs[Keys.SHOW_CPU] ?: true,
                showGpu = prefs[Keys.SHOW_GPU] ?: true,
                showRam = prefs[Keys.SHOW_RAM] ?: true,
                showPower = prefs[Keys.SHOW_POWER] ?: false,
                showSparkline = prefs[Keys.SHOW_SPARKLINE] ?: true,
                targetFps = prefs[Keys.TARGET_FPS] ?: 60,
                lockPosition = prefs[Keys.LOCK_POSITION] ?: false,
            )
            val updated = transform(current)
            prefs[Keys.LAYOUT_MODE] = updated.layoutMode.name
            prefs[Keys.OPACITY] = updated.opacity
            prefs[Keys.SCALE] = updated.scale
            prefs[Keys.SAMPLE_INTERVAL_MS] = updated.sampleIntervalMs
            prefs[Keys.SHOW_FPS] = updated.showFps
            prefs[Keys.SHOW_FRAME_TIME] = updated.showFrameTime
            prefs[Keys.SHOW_TEMP] = updated.showTemp
            prefs[Keys.SHOW_CPU] = updated.showCpu
            prefs[Keys.SHOW_GPU] = updated.showGpu
            prefs[Keys.SHOW_RAM] = updated.showRam
            prefs[Keys.SHOW_POWER] = updated.showPower
            prefs[Keys.SHOW_SPARKLINE] = updated.showSparkline
            prefs[Keys.TARGET_FPS] = updated.targetFps
            prefs[Keys.LOCK_POSITION] = updated.lockPosition
        }
    }

    suspend fun setSelectedGameName(gameName: String) {
        context.overlayDataStore.edit { prefs ->
            prefs[Keys.GAME_NAME] = gameName.trim().ifBlank { "游戏性能测试" }
        }
    }
}
