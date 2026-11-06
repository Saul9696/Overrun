package com.example.overrun.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.overrun.ui.components.LocalReduceMotion
import com.example.overrun.ui.components.SpaceBackground
import com.example.overrun.ui.components.arcadeButton

@Composable
fun StartScreen(onPlay: () -> Unit, onSettings: () -> Unit) {
    val reduceMotion = LocalReduceMotion.current
    val infiniteTransition = rememberInfiniteTransition()
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.7f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Reverse)
    )
    val glow by infiniteTransition.animateFloat(
        initialValue = 0.3f, targetValue = 0.7f,
        animationSpec = infiniteRepeatable(tween(800, easing = LinearEasing), RepeatMode.Reverse)
    )
    val displayPulse = if (reduceMotion) 0.85f else pulse
    val displayGlow = if (reduceMotion) 0.5f else glow

    Box(modifier = Modifier.fillMaxSize()) {
        SpaceBackground(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "OVERRUN",
                fontSize = 56.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF42A5F5).copy(alpha = displayPulse),
                style = androidx.compose.ui.text.TextStyle(
                    shadow = Shadow(
                        color = Color(0xFF42A5F5).copy(alpha = displayGlow * 0.8f),
                        offset = Offset(0f, 0f),
                        blurRadius = 20f
                    )
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "\"Survive the onslaught. It's that or dust.\" — Kade",
                fontSize = 16.sp,
                color = Color(0xFF81D4FA).copy(alpha = displayPulse * 0.8f)
            )
            Spacer(modifier = Modifier.height(60.dp))
            Button(
                onClick = onPlay,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF1565C0).copy(alpha = displayPulse)
                ),
                modifier = Modifier
                    .width(200.dp)
                    .height(56.dp)
                    .arcadeButton(RoundedCornerShape(16.dp))
            ) {
                Text(text = "PLAY", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(12.dp))
            TextButton(
                onClick = onSettings,
                modifier = Modifier
                    .height(48.dp)
                    .arcadeButton(RoundedCornerShape(12.dp), Color(0xFF81D4FA).copy(alpha = 0.3f))
            ) {
                Text(
                    text = "SETTINGS",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF81D4FA)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Drag anywhere to move",
                fontSize = 14.sp,
                color = Color(0xFF81D4FA).copy(alpha = 0.7f)
            )
            Text(
                text = "Guns fire automatically",
                fontSize = 14.sp,
                color = Color(0xFF81D4FA).copy(alpha = 0.7f)
            )
            Text(
                text = "Tap 💣 to clear the screen",
                fontSize = 14.sp,
                color = Color(0xFF81D4FA).copy(alpha = 0.7f)
            )
        }
    }
}
