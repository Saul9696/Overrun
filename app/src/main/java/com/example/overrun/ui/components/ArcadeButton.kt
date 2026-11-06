package com.example.overrun.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class GameButtonStyle { PRIMARY, SECONDARY, DANGER }

private val AmberFill = Brush.verticalGradient(listOf(Color(0xFFFFC56B), Color(0xFFFF9800), Color(0xFFF57C00)))
private val QuietFill = SolidColor(Color(0x38A9DCF7))
private val DangerFill = SolidColor(Color(0x52FF5252))

/** The one button used across the game: a cut-corner slab with no outline. */
@Composable
fun GameButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: GameButtonStyle = GameButtonStyle.SECONDARY,
    enabled: Boolean = true,
    large: Boolean = false
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = CutCornerShape(topStart = if (large) 16.dp else 12.dp, bottomEnd = if (large) 16.dp else 12.dp)
    val fill = when (style) {
        GameButtonStyle.PRIMARY -> AmberFill
        GameButtonStyle.SECONDARY -> QuietFill
        GameButtonStyle.DANGER -> DangerFill
    }
    val textColor = when (style) {
        GameButtonStyle.PRIMARY -> Color(0xFF1F1000)
        GameButtonStyle.SECONDARY -> Color(0xFFE4F3FC)
        GameButtonStyle.DANGER -> Color(0xFFFFD6D1)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(if (large) 58.dp else 50.dp)
            .widthIn(min = 120.dp)
            .graphicsLayer {
                val scale = if (pressed) 0.96f else 1f
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.5f
            }
            .clip(shape)
            .background(fill)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 20.dp)
    ) {
        Text(
            text = text.uppercase(),
            fontSize = if (large) 22.sp else 15.sp,
            fontWeight = if (large) FontWeight.ExtraBold else FontWeight.Bold,
            letterSpacing = if (large) 7.sp else 2.sp,
            color = textColor
        )
    }
}
