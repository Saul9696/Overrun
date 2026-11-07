package com.example.overrun.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.overrun.game.kadeGameOverMessages
import com.example.overrun.ui.components.GameButton
import com.example.overrun.ui.components.GameButtonStyle
import com.example.overrun.ui.components.IceText
import com.example.overrun.ui.components.LocalReduceMotion
import com.example.overrun.ui.components.ScreenBackdrop
import com.example.overrun.ui.components.ScreenCaption
import com.example.overrun.ui.components.ScreenTitle
import com.example.overrun.ui.components.StarGold
import com.example.overrun.ui.components.StatRow
import com.example.overrun.ui.components.StatTile
import com.example.overrun.ui.components.drawSparkShip
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun GameOverScreen(
    level: Int,
    score: Int,
    bestCombo: Int,
    timeSec: Float,
    endlessStage: Int? = null,
    endlessBest: Int = 0,
    newBest: Boolean = false,
    onRetry: () -> Unit,
    onMainMenu: () -> Unit
) {
    BackHandler(onBack = onMainMenu)
    val reduceMotion = LocalReduceMotion.current
    var time by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) return@LaunchedEffect
        var last = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (last != 0L) time += min((nanos - last) / 1_000_000_000f, 0.05f)
                last = nanos
            }
        }
    }
    val message = remember { kadeGameOverMessages[Random.nextInt(kadeGameOverMessages.size)] }

    ScreenBackdrop(glow = Color(0xFFB0202E)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 28.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(170.dp)) {
                val unit = size.height * 0.3f
                drawSparkShip(
                    cx = size.width / 2f + sin(time * 0.4f) * unit * 0.1f,
                    cy = size.height / 2f + sin(time * 0.6f) * unit * 0.06f,
                    unit = unit,
                    time = time * 0.25f,
                    thrust = 0.02f,
                    degrees = 28f + sin(time * 0.3f) * 6f
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            ScreenCaption(
                if (endlessStage != null) "ENDLESS  ·  STAGE $endlessStage" else "LEVEL $level",
                color = Color(0xFFFF9E94)
            )
            Spacer(modifier = Modifier.height(4.dp))
            ScreenTitle("SPARK IS DOWN", fontSize = 30.sp)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "“$message”",
                color = IceText,
                fontSize = 16.sp,
                fontStyle = FontStyle.Italic,
                textAlign = TextAlign.Center
            )
            if (newBest) {
                Spacer(modifier = Modifier.height(12.dp))
                ScreenCaption("NEW BEST", color = StarGold)
            }
            Spacer(modifier = Modifier.height(if (newBest) 14.dp else 26.dp))
            StatRow {
                StatTile("SCORE", "$score", Modifier.weight(1f))
                if (endlessStage != null) {
                    StatTile("BEST", "$endlessBest", Modifier.weight(1f))
                } else {
                    StatTile("TIME", "${timeSec.toInt()}s", Modifier.weight(1f))
                }
                StatTile("COMBO", "$bestCombo", Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(30.dp))
            GameButton(
                text = "Retry",
                onClick = onRetry,
                style = GameButtonStyle.PRIMARY,
                modifier = Modifier.width(240.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            GameButton(text = "Main Menu", onClick = onMainMenu, modifier = Modifier.width(240.dp))
        }
    }
}
