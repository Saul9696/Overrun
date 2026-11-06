package com.example.overrun.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.overrun.game.themeForLevel
import com.example.overrun.ui.components.GameButton
import com.example.overrun.ui.components.IceText
import com.example.overrun.ui.components.PanelFill
import com.example.overrun.ui.components.PanelShape
import com.example.overrun.ui.components.ScreenBackdrop
import com.example.overrun.ui.components.ScreenCaption
import com.example.overrun.ui.components.ScreenTitle
import com.example.overrun.ui.components.StarGold
import com.example.overrun.ui.components.StarRating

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
    BackHandler(onBack = onBack)
    var showResetConfirm by remember { mutableStateOf(false) }

    ScreenBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ScreenCaption("HOLD THE SKY")
            Spacer(modifier = Modifier.height(4.dp))
            ScreenTitle("SELECT LEVEL")
            Spacer(modifier = Modifier.height(18.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
            ) {
                for (level in 1..5) {
                    LevelCard(
                        level = level,
                        unlocked = level <= lastCompletedLevel + 1,
                        isNext = level == lastCompletedLevel + 1,
                        score = bestScores[level - 1],
                        stars = bestStars[level - 1],
                        combo = bestCombos[level - 1],
                        time = bestTimes[level - 1],
                        onClick = { onLevelSelect(level) }
                    )
                }
            }

            TextButton(onClick = { showResetConfirm = true }) {
                Text(text = "Reset Progress", fontSize = 12.sp, color = IceText.copy(alpha = 0.6f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GameButton(text = "Settings", onClick = onSettings, modifier = Modifier.weight(1f))
                GameButton(text = "Back", onClick = onBack, modifier = Modifier.weight(1f))
            }
        }

        if (showResetConfirm) {
            AlertDialog(
                onDismissRequest = { showResetConfirm = false },
                title = { Text("Reset all progress?") },
                text = { Text("Your scores, stars and unlocked levels will be erased. This can't be undone.") },
                confirmButton = {
                    TextButton(onClick = {
                        showResetConfirm = false
                        onResetProgress()
                    }) { Text("Reset") }
                },
                dismissButton = {
                    TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
                }
            )
        }
    }
}

@Composable
private fun LevelCard(
    level: Int,
    unlocked: Boolean,
    isNext: Boolean,
    score: Int,
    stars: Int,
    combo: Int,
    time: Float,
    onClick: () -> Unit
) {
    val theme = themeForLevel(level)
    val accent = if (unlocked) Color(theme.accent) else Color.White.copy(alpha = 0.3f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(84.dp)
            .alpha(if (unlocked) 1f else 0.6f)
            .clip(PanelShape)
            .background(PanelFill)
            .clickable(enabled = unlocked, role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.width(4.dp).fillMaxHeight().background(accent))
        Text(
            text = "$level",
            modifier = Modifier.width(56.dp).padding(start = 8.dp),
            color = accent,
            fontSize = 34.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = theme.name,
                color = if (unlocked) Color.White else Color.White.copy(alpha = 0.6f),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = theme.subtitle,
                color = IceText.copy(alpha = 0.7f),
                fontSize = 12.sp
            )
        }
        Column(
            modifier = Modifier.padding(end = 16.dp),
            horizontalAlignment = Alignment.End
        ) {
            when {
                !unlocked -> LockIcon()
                score > 0 -> {
                    StarRating(stars = stars, size = 16.dp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "$score", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    if (combo > 0 || time > 0f) {
                        Text(
                            text = "x$combo  ·  ${time.toInt()}s",
                            color = IceText.copy(alpha = 0.7f),
                            fontSize = 11.sp
                        )
                    }
                }
                isNext -> Text(
                    text = "NEXT",
                    color = StarGold,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
            }
        }
    }
}

@Composable
private fun LockIcon() {
    Canvas(modifier = Modifier.size(20.dp)) {
        val w = size.width
        val tone = Color.White.copy(alpha = 0.55f)
        drawArc(
            color = tone,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.26f, w * 0.08f),
            size = Size(w * 0.48f, w * 0.56f),
            style = Stroke(w * 0.1f)
        )
        drawRoundRect(tone, Offset(w * 0.14f, w * 0.42f), Size(w * 0.72f, w * 0.54f), CornerRadius(w * 0.1f))
    }
}
