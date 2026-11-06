package com.example.overrun.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.overrun.game.themeForLevel
import com.example.overrun.ui.components.GameButton
import com.example.overrun.ui.components.GameButtonStyle
import com.example.overrun.ui.components.IceText
import com.example.overrun.ui.components.LocalReduceMotion
import com.example.overrun.ui.components.ScreenBackdrop
import com.example.overrun.ui.components.ScreenCaption
import com.example.overrun.ui.components.ScreenTitle
import com.example.overrun.ui.components.StarGold
import com.example.overrun.ui.components.StarRating
import com.example.overrun.ui.components.StatRow
import com.example.overrun.ui.components.StatTile

@Composable
fun LevelCompleteScreen(
    level: Int,
    score: Int,
    bestScore: Int,
    bestTime: Float,
    bestCombo: Int,
    timeSec: Float,
    perfect: Boolean,
    stars: Int,
    hasNextLevel: Boolean,
    onNextLevel: () -> Unit,
    onContinueEnding: () -> Unit,
    onRetry: () -> Unit,
    onMainMenu: () -> Unit
) {
    BackHandler(onBack = onMainMenu)
    val reduceMotion = LocalReduceMotion.current
    val gameWon = level >= 5
    val earned = stars.coerceIn(0, 3)
    val reveal = remember { Animatable(if (reduceMotion) 3f else 0f) }
    val count = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(Unit) {
        count.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
        reveal.animateTo(3f, tween(1000, easing = LinearEasing))
    }

    ScreenBackdrop(glow = if (gameWon) Color(0xFFB8761E) else Color(0xFF1E7A8C)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 28.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            ScreenCaption(
                if (gameWon) "THE FLAGSHIP IS DESTROYED" else "LEVEL $level  ·  ${themeForLevel(level).name.uppercase()}",
                color = if (gameWon) StarGold else IceText
            )
            Spacer(modifier = Modifier.height(6.dp))
            ScreenTitle(if (gameWon) "VICTORY" else "SKY HELD", fontSize = 38.sp)
            if (gameWon) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "The sky is clear. But the promise isn't kept yet.",
                    color = IceText,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            StarRating(stars = earned, size = 44.dp, reveal = { reveal.value })
            Spacer(modifier = Modifier.height(20.dp))
            ScreenCaption("SCORE")
            Text(
                text = "${(score * count.value).toInt()}",
                color = Color.White,
                fontSize = 44.sp,
                fontWeight = FontWeight.ExtraBold
            )
            val tag = when {
                perfect -> "PERFECT CLEAR"
                score >= bestScore && score > 0 -> "NEW BEST"
                else -> null
            }
            Text(
                text = tag ?: " ",
                color = StarGold,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.height(16.dp))
            StatRow {
                StatTile("TIME", "${timeSec.toInt()}s", Modifier.weight(1f))
                StatTile("COMBO", "$bestCombo", Modifier.weight(1f))
                StatTile("BEST", "$bestScore", Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(26.dp))
            if (gameWon) {
                GameButton(
                    text = "Continue",
                    onClick = onContinueEnding,
                    style = GameButtonStyle.PRIMARY,
                    modifier = Modifier.width(240.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
            if (hasNextLevel) {
                GameButton(
                    text = "Next Level",
                    onClick = onNextLevel,
                    style = GameButtonStyle.PRIMARY,
                    modifier = Modifier.width(240.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
            GameButton(
                text = if (gameWon) "Play Again" else "Retry",
                onClick = onRetry,
                modifier = Modifier.width(240.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            GameButton(text = "Menu", onClick = onMainMenu, modifier = Modifier.width(240.dp))
        }
    }
}
