package com.example.overrun.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

val IceText = Color(0xFFA9DCF7)
val PanelFill = Color(0xB30E1430)
val StarGold = Color(0xFFFFC56B)

val PanelShape: Shape = CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp)

/**
 * The backdrop shared by every menu screen: the same space and planet horizon as the main menu.
 * [glow] tints the light behind the content to set the mood of the screen.
 */
@Composable
fun ScreenBackdrop(
    glow: Color = Color(0xFF6A2AA8),
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF03050C))) {
        SpaceBackground(
            modifier = Modifier.fillMaxSize(),
            starCount = 110,
            nebulaCount = 2,
            gradientColors = listOf(Color(0xFF050818), Color(0xFF0B1038), Color(0xFF1C1560))
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            softGlow(Offset(w * 0.5f, h * 0.26f), w * 0.95f, glow, 0.3f)
            val radius = h * 0.66f
            drawMenuPlanet(Offset(w * 0.5f, h * 0.93f + radius), radius, 0f)
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color.Transparent, Color(0xB303050C)),
                    startY = h * 0.72f,
                    endY = h
                ),
                topLeft = Offset(0f, h * 0.72f),
                size = Size(w, h * 0.28f)
            )
        }
        content()
    }
}

@Composable
fun ScreenTitle(text: String, modifier: Modifier = Modifier, color: Color = Color.White, fontSize: TextUnit = 28.sp) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 4.sp,
        textAlign = TextAlign.Center
    )
}

@Composable
fun ScreenCaption(text: String, modifier: Modifier = Modifier, color: Color = IceText) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 3.sp,
        textAlign = TextAlign.Center
    )
}

/** A small panel with a caption above a value, for end-of-run results. */
@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(PanelShape)
            .background(PanelFill)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = label, color = IceText, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.5.sp)
        Text(text = value, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}

private fun DrawScope.drawStarShape(center: Offset, radius: Float, color: Color) {
    val star = Path().apply {
        for (i in 0 until 10) {
            val reach = if (i % 2 == 0) radius else radius * 0.46f
            val angle = -1.5708f + i * 0.62832f
            val x = center.x + cos(angle) * reach
            val y = center.y + sin(angle) * reach
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    drawPath(star, color)
}

/**
 * Three drawn stars with [stars] earned. [reveal] runs from 0 to 3 to pop them in one at a time;
 * it is read while drawing, so animating it does not recompose the screen.
 */
@Composable
fun StarRating(stars: Int, size: Dp, modifier: Modifier = Modifier, reveal: () -> Float = { 3f }) {
    Canvas(
        modifier = modifier
            .width(size * 3 + 8.dp)
            .height(size)
            .semantics { contentDescription = "$stars of 3 stars" }
    ) {
        val cell = this.size.height
        val gap = (this.size.width - cell * 3f) / 2f
        for (i in 0 until 3) {
            val center = Offset(cell / 2f + i * (cell + gap), cell / 2f)
            drawStarShape(center, cell * 0.5f, Color.White.copy(alpha = 0.14f))
            if (i < stars) {
                val t = (reveal() - i).coerceIn(0f, 1f)
                val pop = if (t < 0.7f) t / 0.7f * 1.25f else 1.25f - (t - 0.7f) / 0.3f * 0.25f
                if (t > 0f) {
                    scale(pop, pop, pivot = center) { drawStarShape(center, cell * 0.5f, StarGold) }
                }
            }
        }
    }
}

@Composable
fun StatRow(content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), content = content)
}
