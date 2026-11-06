package com.example.overrun.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.overrun.ui.components.GameButtonStyle
import com.example.overrun.ui.components.GameButton
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
    val transition = rememberInfiniteTransition()
    val pulse by transition.animateFloat(
        initialValue = 0.7f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600, easing = LinearEasing), RepeatMode.Reverse)
    )
    val gameWon = level >= 5
    val titleColor = if (gameWon) Color(0xFFFFD54F) else Color(0xFF66BB6A)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF1B5E20), Color(0xFF0D1117)),
                    center = Offset(500f, 300f),
                    radius = 800f
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = if (gameWon) "THE FLAGSHIP IS DESTROYED" else "LEVEL $level",
                fontSize = 22.sp,
                fontWeight = FontWeight.Medium,
                color = titleColor.copy(alpha = 0.85f)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (gameWon) "VICTORY" else "COMPLETE!",
                fontSize = if (gameWon) 48.sp else 42.sp,
                fontWeight = FontWeight.Bold,
                color = titleColor.copy(alpha = pulse),
                style = androidx.compose.ui.text.TextStyle(
                    shadow = Shadow(
                        color = titleColor.copy(alpha = 0.55f),
                        offset = Offset(0f, 0f),
                        blurRadius = 18f
                    )
                )
            )
            if (gameWon) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "The sky is clear. But the promise isn't kept yet.",
                    fontSize = 16.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
            Spacer(modifier = Modifier.height(if (gameWon) 24.dp else 32.dp))
            Text(
                text = "Score: $score",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Best: $bestScore",
                fontSize = 18.sp,
                color = Color(0xFF81D4FA)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Time: ${timeSec.toInt()}s  ·  Best Combo: $bestCombo",
                fontSize = 15.sp,
                color = Color.White.copy(alpha = 0.75f)
            )
            if (bestTime > 0f) {
                Text(
                    text = "Best Time: ${bestTime.toInt()}s",
                    fontSize = 13.sp,
                    color = Color(0xFF81D4FA).copy(alpha = 0.8f)
                )
            }
            if (perfect) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "PERFECT CLEAR",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFD54F)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "★".repeat(stars.coerceIn(0, 3)) + "☆".repeat(3 - stars.coerceIn(0, 3)),
                fontSize = 30.sp,
                color = Color(0xFFFFCA28)
            )
            Spacer(modifier = Modifier.height(40.dp))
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
