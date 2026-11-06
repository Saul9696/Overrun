package com.example.overrun.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.overrun.game.themeForLevel
import com.example.overrun.ui.components.LocalReduceMotion
import com.example.overrun.ui.components.SpaceBackground
import com.example.overrun.ui.components.arcadeButton

@Composable
fun LevelSelectScreen(
    bestScores: List<Int>,
    bestStars: List<Int>,
    bestCombos: List<Int>,
    bestTimes: List<Float>,
    lastCompletedLevel: Int,
    onLevelSelect: (Int) -> Unit,
    onBack: () -> Unit,
    onResetProgress: () -> Unit,
    onSettings: () -> Unit
) {
    var showResetConfirm by remember { mutableStateOf(false) }
    val reduceMotion = LocalReduceMotion.current
    val transition = rememberInfiniteTransition()
    val glowPulse by transition.animateFloat(
        initialValue = 0.6f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1000, easing = LinearEasing), RepeatMode.Reverse)
    )
    val displayGlow = if (reduceMotion) 0.8f else glowPulse

    Box(modifier = Modifier.fillMaxSize()) {
        SpaceBackground(
            modifier = Modifier.fillMaxSize(),
            gradientColors = listOf(Color(0xFF0D1117), Color(0xFF1A237E), Color(0xFF000000))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "SELECT LEVEL",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF42A5F5).copy(alpha = displayGlow)
            )
            Spacer(modifier = Modifier.height(28.dp))

            for (i in 1..5) {
                val unlocked = i <= lastCompletedLevel + 1
                val score = bestScores[i - 1]
                val stars = bestStars[i - 1]
                val combo = bestCombos[i - 1]
                val time = bestTimes[i - 1]
                val theme = themeForLevel(i)
                val bgColors = if (unlocked)
                    listOf(Color(theme.skyTop).copy(alpha = 0.85f), Color(theme.skyBottom).copy(alpha = 0.95f))
                else
                    listOf(Color(0xFF333333), Color(0xFF222222))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.horizontalGradient(bgColors))
                        .border(
                            width = if (unlocked) (1.5f * displayGlow).dp else 0.dp,
                            color = if (unlocked) Color(theme.accent).copy(alpha = displayGlow * 0.8f) else Color.Transparent,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .then(
                            if (unlocked) Modifier.clickable(role = Role.Button) { onLevelSelect(i) }
                            else Modifier
                        )
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Level $i",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (unlocked) Color.White else Color(0xFF666666)
                            )
                            Text(
                                text = theme.name,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (unlocked) Color(theme.accent).copy(alpha = 0.8f) else Color(0xFF555555)
                            )
                        }
                        if (!unlocked) {
                            Text(
                                text = "LOCKED",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF555555)
                            )
                        } else if (score > 0) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "★".repeat(stars) + "☆".repeat(3 - stars),
                                    fontSize = 15.sp,
                                    color = Color(0xFFFFCA28)
                                )
                                Text(
                                    text = "Best: $score",
                                    fontSize = 13.sp,
                                    color = Color(theme.accent)
                                )
                                if (combo > 0 || time > 0f) {
                                    Text(
                                        text = "Combo $combo  ·  ${time.toInt()}s",
                                        fontSize = 11.sp,
                                        color = Color.White.copy(alpha = 0.55f)
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "NEW",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF66BB6A)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            TextButton(
                onClick = { showResetConfirm = true },
                modifier = Modifier.height(48.dp)
            ) {
                Text(text = "Reset Progress", fontSize = 12.sp, color = Color(0xFF78909C))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = onSettings,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .arcadeButton(RoundedCornerShape(12.dp))
                ) {
                    Text(text = "Settings", fontSize = 16.sp)
                }
                Button(
                    onClick = onBack,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF37474F)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .arcadeButton(RoundedCornerShape(12.dp))
                ) {
                    Text(text = "Back", fontSize = 16.sp)
                }
            }
        }
    }
}
