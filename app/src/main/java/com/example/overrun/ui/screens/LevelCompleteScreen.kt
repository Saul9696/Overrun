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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.overrun.ui.components.arcadeButton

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
                text = if (gameWon) "ALL 5 LEVELS CLEARED" else "LEVEL $level",
                fontSize = 22.sp,
                fontWeight = FontWeight.Medium,
                color = titleColor.copy(alpha = 0.85f)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (gameWon) "YOU WIN!" else "COMPLETE!",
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
                    text = "The sky is clear. Far away, a lantern is still lit.",
                    fontSize = 16.sp,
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
            Row {
                if (hasNextLevel) {
                    Button(
                        onClick = onNextLevel,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF2E7D32).copy(alpha = pulse)
                        ),
                        modifier = Modifier.arcadeButton(RoundedCornerShape(14.dp))
                    ) {
                        Text(text = "Next Level", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Button(
                    onClick = onRetry,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (gameWon) Color(0xFFF9A825) else Color(0xFF1565C0)
                    ),
                    modifier = Modifier.arcadeButton(RoundedCornerShape(14.dp))
                ) {
                    Text(
                        text = if (gameWon) "Play Again" else "Retry",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Button(
                    onClick = onMainMenu,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF37474F)),
                    modifier = Modifier.arcadeButton(RoundedCornerShape(14.dp))
                ) {
                    Text(text = "Menu", fontSize = 17.sp)
                }
            }
        }
    }
}
