package com.example.artir.ar

import android.graphics.BitmapFactory
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.artir.Settings
import com.example.artir.game.Game
import com.example.artir.game.GameView
import com.example.artir.game.State
import com.google.ar.core.AugmentedImageDatabase
import com.google.ar.core.Config
import io.github.sceneview.ar.ARSceneView

@Composable
fun GameScreen(settings: Settings, onFinished: (hits: Int, shots: Int) -> Unit) {
    val context = LocalContext.current
    val game = remember(settings) { Game(settings) }
    val overlay = remember(game) { GameView(context, game) }
    val targetBitmap = remember(context) {
        context.assets.open("target.jpg").use { BitmapFactory.decodeStream(it) }
    }

    LaunchedEffect(game.state) {
        if (game.state == State.RESULT) onFinished(game.hits, game.shots)
    }

    Box(Modifier.fillMaxSize()) {
        ARSceneView(
            modifier = Modifier.fillMaxSize(),
            planeRenderer = false,
            sessionConfiguration = { session, config ->
                config.augmentedImageDatabase = AugmentedImageDatabase(session).apply {
                    addImage("target", targetBitmap, 0.2f) // ширина распечатки в метрах
                }
                config.focusMode = Config.FocusMode.AUTO
                config.planeFindingMode = Config.PlaneFindingMode.DISABLED
                config.updateMode = Config.UpdateMode.LATEST_CAMERA_IMAGE
            },
            onSessionUpdated = { session, frame ->
                game.update(session, frame, overlay.width, overlay.height)
                overlay.postInvalidate()
            }
        ) {
            val red = remember(materialLoader) {
                materialLoader.createColorInstance(Color(0xFFD32F2F), metallic = 0f, roughness = 0.7f, reflectance = 0.3f)
            }
            val white = remember(materialLoader) {
                materialLoader.createColorInstance(Color(0xFFFFFFFF), metallic = 0f, roughness = 0.7f, reflectance = 0.3f)
            }
            game.targets.forEach { target ->
                key(target.id) {
                    AnchorNode(
                        anchor = target.anchor,
                        apply = {
                            isEditable = false
                            isTouchable = false
                            addChildNode(createTargetNode(engine, red, white))
                        }
                    )
                }
            }
        }
        AndroidView(factory = { overlay }, modifier = Modifier.fillMaxSize())
    }
}
