package com.example.artir

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.artir.ar.GameScreen
import com.example.artir.ui.MenuScreen
import com.example.artir.ui.SettingsDialog
import com.example.artir.ui.StatsScreen

class MainActivity : ComponentActivity() {
    private val cameraPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) showApp() else finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            cameraPermission.launch(Manifest.permission.CAMERA)
            return
        }
        showApp()
    }

    private fun showApp() = setContent { ArTirApp(onExit = { finish() }) }
}

private enum class Screen { MENU, GAME, STATS }

private data class Stats(val hits: Int, val shots: Int, val durationSec: Int)

@Composable
private fun ArTirApp(onExit: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("artir_settings", Context.MODE_PRIVATE) }
    var settings by remember { mutableStateOf(loadSettings(prefs)) }
    var screen by remember { mutableStateOf(Screen.MENU) }
    var showSettings by remember { mutableStateOf(false) }
    var stats by remember { mutableStateOf(Stats(0, 0, settings.durationSec)) }

    when (screen) {
        Screen.MENU -> MenuScreen(
            onStart = { screen = Screen.GAME },
            onSettings = { showSettings = true },
            onExit = onExit
        )
        Screen.GAME -> GameScreen(
            settings = settings,
            onFinished = { hits, shots ->
                stats = Stats(hits, shots, settings.durationSec)
                screen = Screen.STATS
            }
        )
        Screen.STATS -> StatsScreen(
            hits = stats.hits,
            shots = stats.shots,
            durationSec = stats.durationSec,
            onRestart = { screen = Screen.GAME },
            onMenu = { screen = Screen.MENU }
        )
    }

    if (showSettings) {
        SettingsDialog(
            settings = settings,
            onSave = { updated ->
                settings = updated
                saveSettings(prefs, updated)
                showSettings = false
            },
            onDismiss = { showSettings = false }
        )
    }
}
