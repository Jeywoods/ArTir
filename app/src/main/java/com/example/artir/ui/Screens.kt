package com.example.artir.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.artir.MAX_DURATION_SEC
import com.example.artir.MAX_INTERVAL_TENTHS
import com.example.artir.MIN_DURATION_SEC
import com.example.artir.MIN_INTERVAL_TENTHS
import com.example.artir.Settings
import kotlin.math.roundToInt

private val Background = Color(0xFF101418)
private val Surface = Color(0xFF1C232B)
private val Muted = Color(0xFFB0BEC5)
private val Accent = Color(0xFF2E7D32)
private val ButtonColor = Color(0xFF263238)

@Composable
private fun Label(
    text: String,
    size: Int = 20,
    color: Color = Color.White,
    weight: FontWeight = FontWeight.Normal,
    align: TextAlign = TextAlign.Center,
    modifier: Modifier = Modifier
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = TextStyle(
            color = color,
            fontSize = size.sp,
            fontWeight = weight,
            textAlign = align
        )
    )
}

@Composable
private fun AppButton(
    text: String,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (accent) Accent else ButtonColor)
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Label(text, 18, weight = FontWeight.Bold)
    }
}

@Composable
fun MenuScreen(
    onStart: () -> Unit,
    onSettings: () -> Unit,
    onExit: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Label("AR Тир", 34, weight = FontWeight.Bold)
        Spacer(Modifier.height(48.dp))
        AppButton("Начать", Modifier.fillMaxWidth(), accent = true, onClick = onStart)
        Spacer(Modifier.height(16.dp))
        AppButton("Настройки", Modifier.fillMaxWidth(), onClick = onSettings)
        Spacer(Modifier.height(16.dp))
        AppButton("Выход", Modifier.fillMaxWidth(), onClick = onExit)
    }
}

@Composable
fun StatsScreen(
    hits: Int,
    shots: Int,
    durationSec: Int,
    onRestart: () -> Unit,
    onMenu: () -> Unit
) {
    val accuracy = if (shots == 0) 0 else hits * 100 / shots
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Label("Игра окончена", 30, weight = FontWeight.Bold)
        Spacer(Modifier.height(32.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Label("Попаданий: $hits", 22)
            Label("Выстрелов: $shots", 22)
            Label("Точность: $accuracy%", 22)
            Label("Длительность: $durationSec с", 22)
        }
        Spacer(Modifier.height(48.dp))
        AppButton("Начать заново", Modifier.fillMaxWidth(), accent = true, onClick = onRestart)
        Spacer(Modifier.height(16.dp))
        AppButton("Выйти из игры", Modifier.fillMaxWidth(), onClick = onMenu)
    }
}

@Composable
private fun SettingRow(
    title: String,
    value: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        Label(title, 15, color = Muted, align = TextAlign.Start, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppButton("−", Modifier.width(56.dp), onClick = onMinus)
            Label(value, 22, weight = FontWeight.Bold, modifier = Modifier.weight(1f))
            AppButton("+", Modifier.width(56.dp), onClick = onPlus)
        }
    }
}

@Composable
fun SettingsDialog(
    settings: Settings,
    onSave: (Settings) -> Unit,
    onDismiss: () -> Unit
) {
    var durationSec by remember { mutableIntStateOf(settings.durationSec) }
    var intervalTenths by remember {
        mutableIntStateOf(
            (settings.spawnIntervalSec * 10f).roundToInt()
                .coerceIn(MIN_INTERVAL_TENTHS, MAX_INTERVAL_TENTHS)
        )
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .padding(24.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Surface)
                .padding(24.dp)
        ) {
            Label("Настройки", 24, weight = FontWeight.Bold)
            Spacer(Modifier.height(24.dp))
            SettingRow(
                title = "Длительность игры, с",
                value = durationSec.toString(),
                onMinus = { durationSec = (durationSec - 10).coerceAtLeast(MIN_DURATION_SEC) },
                onPlus = { durationSec = (durationSec + 10).coerceAtMost(MAX_DURATION_SEC) }
            )
            Spacer(Modifier.height(20.dp))
            SettingRow(
                title = "Интервал появления мишеней, с",
                value = "${intervalTenths / 10}.${intervalTenths % 10}",
                onMinus = { intervalTenths = (intervalTenths - 1).coerceAtLeast(MIN_INTERVAL_TENTHS) },
                onPlus = { intervalTenths = (intervalTenths + 1).coerceAtMost(MAX_INTERVAL_TENTHS) }
            )
            Spacer(Modifier.height(28.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AppButton("Отмена", Modifier.weight(1f), onClick = onDismiss)
                AppButton(
                    "Сохранить",
                    Modifier.weight(1f),
                    accent = true,
                    onClick = { onSave(Settings(durationSec, intervalTenths / 10f)) }
                )
            }
        }
    }
}
