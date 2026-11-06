package com.example.overrun.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

fun Modifier.arcadeButton(
    shape: Shape = RoundedCornerShape(14.dp),
    outline: Color = Color.White.copy(alpha = 0.24f),
    elevation: Dp = 7.dp
): Modifier = this
    .shadow(elevation = elevation, shape = shape, clip = false)
    .border(width = 1.5.dp, color = outline, shape = shape)
