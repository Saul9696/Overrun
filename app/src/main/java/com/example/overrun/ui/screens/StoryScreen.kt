package com.example.overrun.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.overrun.game.storyBubbles
import com.example.overrun.ui.components.LocalReduceMotion
import com.example.overrun.ui.components.SpaceBackground

private val StoryAccent = Color(0xFF6FD3FF)
private val StoryAccentDeep = Color(0xFF2D7FF9)
private val StoryInk = Color(0xFFEAF3FF)

private val SceneTitles = listOf("DRIFT", "CONTACT", "SCATTER", "CRASH", "DESCENT", "LAST STAND")
private val SceneLocations = listOf(
    "DEEP SPACE",
    "TRANSPORT ORBIT",
    "ESCAPE VECTOR",
    "UNKNOWN ROCK",
    "SURFACE",
    "THE WRECK"
)

@Composable
fun StoryScreen(
    bubbleIndex: Int,
    bubbleCount: Int,
    onNext: () -> Unit,
    onSkip: () -> Unit
) {
    val motion = rememberInfiniteTransition(label = "storyMotion")
    val phase by motion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "storyPhase"
    )
    val reduceMotion = LocalReduceMotion.current
    val time = if (reduceMotion) 0.32f else phase

    val sceneAlpha = remember(bubbleIndex) { Animatable(0f) }
    LaunchedEffect(bubbleIndex) {
        sceneAlpha.animateTo(1f, animationSpec = tween(durationMillis = 520))
    }
    val dialogueAlpha = remember(bubbleIndex) { Animatable(0f) }
    LaunchedEffect(bubbleIndex) {
        dialogueAlpha.animateTo(1f, animationSpec = tween(durationMillis = 460))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF06070F))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = if (bubbleIndex < bubbleCount - 1) "Continue story" else "Start mission"
            ) {
                onNext()
            }
    ) {
        SpaceBackground(
            modifier = Modifier.fillMaxSize(),
            gradientColors = listOf(Color(0xFF0B1024), Color(0xFF07080F), Color(0xFF000000))
        )

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .alpha(sceneAlpha.value)
        ) {
            drawStoryScene(bubbleIndex, time)
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            drawStoryOverlay(size.width, size.height)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            StoryHeader(bubbleIndex = bubbleIndex, bubbleCount = bubbleCount)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(dialogueAlpha.value),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                DialoguePanel(
                    bubbleIndex = bubbleIndex,
                    bubbleCount = bubbleCount,
                    text = storyBubbles[bubbleIndex]
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onSkip,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = Color.White.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.height(44.dp)
                    ) {
                        Text(
                            text = "SKIP INTRO",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.6.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun StoryHeader(bubbleIndex: Int, bubbleCount: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(StoryAccent)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = SceneTitles.getOrElse(bubbleIndex) { "LOG" },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp,
                    color = StoryAccent
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = SceneLocations.getOrElse(bubbleIndex) { "UNKNOWN" },
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                color = Color.White
            )
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0x660B1222))
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = "${bubbleIndex + 1} / $bubbleCount",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = Color.White.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
private fun DialoguePanel(
    bubbleIndex: Int,
    bubbleCount: Int,
    text: String
) {
    val shape = RoundedCornerShape(22.dp)
    val speaker = if (bubbleIndex == 0 || bubbleIndex == 4) "KADE" else "NARRATION"
    val longRead = text.length > 220

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .shadow(18.dp, shape)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xF21A2238), Color(0xF20A0D18))
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(StoryAccent.copy(alpha = 0.42f), Color.White.copy(alpha = 0.05f))
                ),
                shape = shape
            )
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .height(2.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(StoryAccent, StoryAccentDeep, Color.Transparent)
                    )
                )
        )

        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(14.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(StoryAccent)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = speaker,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    color = StoryAccent
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = if (bubbleIndex < bubbleCount - 1) {
                        "TAP TO CONTINUE"
                    } else {
                        "TAP TO START"
                    },
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    color = if (bubbleIndex < bubbleCount - 1) {
                        Color.White.copy(alpha = 0.32f)
                    } else {
                        StoryAccent.copy(alpha = 0.85f)
                    }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = text,
                color = StoryInk,
                fontSize = if (longRead) 14.sp else 15.sp,
                lineHeight = if (longRead) 21.sp else 23.sp,
                textAlign = TextAlign.Start
            )

            Spacer(modifier = Modifier.height(14.dp))

            ProgressDots(count = bubbleCount, current = bubbleIndex)
        }
    }
}

@Composable
private fun ProgressDots(count: Int, current: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(count) { index ->
            val active = index == current
            val seen = index < current
            Box(
                modifier = Modifier
                    .height(4.dp)
                    .width(if (active) 20.dp else 6.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        when {
                            active -> StoryAccent
                            seen -> StoryAccent.copy(alpha = 0.42f)
                            else -> Color.White.copy(alpha = 0.14f)
                        }
                    )
            )
        }
    }
}
