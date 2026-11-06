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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.overrun.game.kadeGameOverMessages
import com.example.overrun.ui.components.arcadeButton
import kotlin.random.Random

@Composable
fun GameOverScreen(
    level: Int,
    score: Int,
    bestCombo: Int,
    timeSec: Float,
    onRetry: () -> Unit,
    onMainMenu: () -> Unit
) {
    val transition = rememberInfiniteTransition()
    val flicker by transition.animateFloat(
        initialValue = 0.6f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(400, easing = LinearEasing), RepeatMode.Reverse)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFFB71C1C), Color(0xFF1A0000), Color(0xFF0D1117)),
                    center = Offset(500f, 200f),
                    radius = 600f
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
                text = "GAME OVER",
                fontSize = 44.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFE53935).copy(alpha = flicker),
                style = androidx.compose.ui.text.TextStyle(
                    shadow = Shadow(
                        color = Color(0xFFE53935).copy(alpha = 0.6f),
                        offset = Offset(0f, 0f),
                        blurRadius = 18f
                    )
                )
            )
            Spacer(modifier = Modifier.height(16.dp))
            val kadeMessage = remember {
                kadeGameOverMessages[Random.nextInt(kadeGameOverMessages.size)]
            }
            Text(
                text = kadeMessage,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF90CAF9),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Score: $score",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Time: ${timeSec.toInt()}s  ·  Best Combo: $bestCombo",
                fontSize = 15.sp,
                color = Color.White.copy(alpha = 0.75f)
            )
            Spacer(modifier = Modifier.height(48.dp))
            Row {
                Button(
                    onClick = onRetry,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
                    modifier = Modifier.arcadeButton(RoundedCornerShape(14.dp))
                ) {
                    Text(text = "Retry", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(14.dp))
                Button(
                    onClick = onMainMenu,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF37474F)),
                    modifier = Modifier.arcadeButton(RoundedCornerShape(14.dp))
                ) {
                    Text(text = "Main Menu", fontSize = 18.sp)
                }
            }
        }
    }
}
