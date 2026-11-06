package com.example.overrun.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.overrun.game.StoryPage
import com.example.overrun.game.storyBubbles
import com.example.overrun.ui.components.LocalReduceMotion
import kotlin.math.min
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val StoryAccent = Color(0xFF6FD3FF)
private val StoryAccentDeep = Color(0xFF2D7FF9)
private val StoryInk = Color(0xFFEAF3FF)

private val SceneTitles = listOf("HOME", "THE SHADOW", "THE ARKS", "THE PROMISE", "LOOKING BACK", "ALONE")
private val SceneLocations = listOf(
    "HEARTH HILL, SOLENNE",
    "THE LAST EVENING",
    "THE LAST ARKS",
    "BOARDING RAMP",
    "ARK ONE, OUTBOUND",
    "THE SKY ABOVE SOLENNE"
)
private val SceneSpeakers = listOf("SOLENNE", "SOLENNE", "SOLENNE", "MIRA", "MIRA", "KADE")

val introPages: List<StoryPage> = storyBubbles.mapIndexed { i, text ->
    StoryPage(SceneTitles[i], SceneLocations[i], SceneSpeakers[i], text)
}

private const val MS_PER_LETTER = 26

@Composable
fun StoryScreen(
    bubbleIndex: Int,
    pages: List<StoryPage>,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    finalHint: String = "TAP TO START",
    skipLabel: String = "SKIP INTRO",
    drawScene: DrawScope.(index: Int, time: Float, tiltX: Float, tiltY: Float) -> Unit = { index, time, x, y ->
        drawStoryScene(index, time, x, y)
    }
) {
    val bubbleCount = pages.size
    val page = pages[bubbleIndex]
    val reduceMotion = LocalReduceMotion.current
    val text = page.text

    var sceneTime by remember(bubbleIndex) { mutableFloatStateOf(0f) }
    var tiltX by remember { mutableFloatStateOf(0f) }
    var tiltY by remember { mutableFloatStateOf(0f) }
    val tiltTarget = rememberTiltTarget(enabled = !reduceMotion)
    LaunchedEffect(bubbleIndex, reduceMotion) {
        if (reduceMotion) {
            sceneTime = STILL_SCENE_TIME
            tiltX = 0f
            tiltY = 0f
            return@LaunchedEffect
        }
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val delta = min((nanos - lastNanos) / 1_000_000_000f, 0.05f)
                    sceneTime += delta
                    val follow = min(delta * 4f, 1f)
                    tiltX += (tiltTarget[0] - tiltX) * follow
                    tiltY += (tiltTarget[1] - tiltY) * follow
                }
                lastNanos = nanos
            }
        }
    }

    val sceneAlpha = remember(bubbleIndex) { Animatable(0f) }
    LaunchedEffect(bubbleIndex) {
        sceneAlpha.animateTo(1f, animationSpec = tween(durationMillis = 700))
    }
    val dialogueAlpha = remember(bubbleIndex) { Animatable(0f) }
    LaunchedEffect(bubbleIndex) {
        dialogueAlpha.animateTo(1f, animationSpec = tween(durationMillis = 460))
    }
    val letters = remember(bubbleIndex) { Animatable(0f) }
    LaunchedEffect(bubbleIndex, reduceMotion) {
        if (reduceMotion) {
            letters.snapTo(text.length.toFloat())
        } else {
            delay(350)
            letters.animateTo(
                text.length.toFloat(),
                tween(text.length * MS_PER_LETTER, easing = LinearEasing)
            )
        }
    }
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF06070F))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = if (bubbleIndex < bubbleCount - 1) "Continue story" else "Start mission"
            ) {
                if (letters.value < text.length) {
                    scope.launch { letters.snapTo(text.length.toFloat()) }
                } else {
                    onNext()
                }
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = sceneAlpha.value }
        ) {
            drawScene(bubbleIndex, sceneTime, tiltX, tiltY)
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
            StoryHeader(page = page, bubbleIndex = bubbleIndex, bubbleCount = bubbleCount)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = dialogueAlpha.value },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                DialoguePanel(
                    bubbleIndex = bubbleIndex,
                    bubbleCount = bubbleCount,
                    speaker = page.speaker,
                    finalHint = finalHint,
                    text = text,
                    visibleLetters = { letters.value.toInt() }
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
                            text = skipLabel,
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
private fun StoryHeader(page: StoryPage, bubbleIndex: Int, bubbleCount: Int) {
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
                    text = page.title,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp,
                    color = StoryAccent
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = page.location,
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
    speaker: String,
    finalHint: String,
    text: String,
    visibleLetters: () -> Int
) {
    val shape = RoundedCornerShape(22.dp)
    val longRead = text.length > 220
    var textLayout by remember { mutableStateOf<TextLayoutResult?>(null) }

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
                        finalHint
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
                textAlign = TextAlign.Start,
                onTextLayout = { textLayout = it },
                modifier = Modifier.revealText({ textLayout }, visibleLetters)
            )

            Spacer(modifier = Modifier.height(14.dp))

            ProgressDots(count = bubbleCount, current = bubbleIndex)
        }
    }
}

/**
 * Typewriter effect done by clipping, so each new letter only costs a redraw of finished text
 * rather than a new text layout.
 */
private fun Modifier.revealText(
    layout: () -> TextLayoutResult?,
    visibleLetters: () -> Int
): Modifier = drawWithContent {
    val result = layout()
    val shown = visibleLetters()
    if (result == null || shown >= result.layoutInput.text.length) {
        drawContent()
    } else if (shown > 0) {
        val line = result.getLineForOffset(shown)
        val top = result.getLineTop(line)
        val revealed = Path().apply {
            addRect(Rect(0f, 0f, size.width, top))
            addRect(
                Rect(0f, top, result.getHorizontalPosition(shown, true), result.getLineBottom(line))
            )
        }
        clipPath(revealed) { this@drawWithContent.drawContent() }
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
