package com.example.overrun.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.overrun.game.Talent
import com.example.overrun.game.TalentBranch
import com.example.overrun.game.TalentBuild
import com.example.overrun.game.TalentIcon
import com.example.overrun.game.TalentId
import com.example.overrun.game.talentById
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun TalentChoiceOverlay(
    choices: List<TalentId>,
    build: TalentBuild,
    onChoose: (TalentId) -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    var shown by remember { mutableStateOf(false) }
    var inputReady by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        shown = true
        delay(520)
        inputReady = true
    }
    AnimatedVisibility(
        visible = shown,
        enter = fadeIn(tween(320)) + scaleIn(tween(320), initialScale = 0.92f),
        exit = fadeOut(tween(180)),
        modifier = Modifier.fillMaxSize()
    ) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF20A0E17))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClickLabel = "Choose an upgrade"
            ) {}
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "POWER CORE ACQUIRED",
                color = Color(0xFFFFD54F),
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.5.sp
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = "CHOOSE AN UPGRADE",
                color = Color.White,
                fontFamily = FontFamily.Monospace,
                fontSize = 25.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TalentBranch.entries.forEach { branch ->
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(branch.accent).copy(alpha = 0.12f))
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${branch.label} ${build.branchRanks(branch)}",
                            color = Color(branch.accent),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                choices.forEach { id ->
                    val talent = talentById(id)
                    TalentCard(
                        talent = talent,
                        currentRank = build.rank(id),
                        enabled = inputReady,
                        onClick = { onChoose(id) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "GAMEPLAY PAUSED  ·  TAP A CARD TO INSTALL",
                color = Color.White.copy(alpha = 0.42f),
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                letterSpacing = 1.5.sp,
                textAlign = TextAlign.Center
            )
        }
    }
    }
}

@Composable
private fun TalentCard(
    talent: Talent,
    currentRank: Int,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = Color(talent.branch.accent)
    val shape = RoundedCornerShape(22.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        accent.copy(alpha = 0.17f),
                        Color(0xFF101827),
                        Color(0xFF0A0F19)
                    )
                )
            )
            .border(1.dp, accent.copy(alpha = 0.62f), shape)
            .semantics {
                role = Role.Button
                contentDescription = "${talent.name}. ${talent.tagline} ${talent.description}"
                onClick(label = "Install ${talent.name}") {
                    if (enabled) {
                        onClick()
                        true
                    } else {
                        false
                    }
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val start = down.position
                    val up = waitForUpOrCancellation()
                    if (up != null && (up.position - start).getDistance() <= viewConfiguration.touchSlop) {
                        onClick()
                    }
                }
            }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(modifier = Modifier.size(74.dp)) {
            drawTalentIcon(talent.icon, accent)
        }
        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = talent.branch.label,
                    color = accent,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.8.sp
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = if (currentRank == 0) "NEW" else "RANK ${currentRank + 1}/${talent.maxRank}",
                    color = accent.copy(alpha = 0.9f),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
            Text(
                text = talent.name,
                color = Color.White,
                fontFamily = FontFamily.Monospace,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = talent.tagline,
                color = accent.copy(alpha = 0.88f),
                fontFamily = FontFamily.Serif,
                fontStyle = FontStyle.Italic,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = talent.description,
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 11.sp,
                lineHeight = 15.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(5.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                repeat(talent.maxRank) { index ->
                    Box(
                        modifier = Modifier
                            .padding(end = 3.dp)
                            .size(width = 13.dp, height = 4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                if (index < currentRank) accent
                                else Color.White.copy(alpha = 0.14f)
                            )
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "INSTALL",
                    color = accent.copy(alpha = 0.9f),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp
                )
            }
        }
    }
}

private fun DrawScope.drawTalentIcon(icon: TalentIcon, accent: Color) {
    val s = min(size.width, size.height)
    val cx = size.width / 2f
    val cy = size.height / 2f
    val white = Color.White

    drawCircle(accent.copy(alpha = 0.13f), s * 0.5f)
    drawCircle(accent.copy(alpha = 0.38f), s * 0.46f, style = Stroke(s * 0.018f))

    when (icon) {
        TalentIcon.COIL -> {
            for (i in 0..2) {
                val radius = s * (0.13f + i * 0.075f)
                drawArc(
                    color = if (i == 1) white else accent,
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(cx - radius, cy - radius * 0.7f),
                    size = Size(radius * 2f, radius * 1.4f),
                    style = Stroke(width = s * 0.034f, cap = StrokeCap.Round)
                )
            }
            drawCircle(white, s * 0.045f, Offset(cx, cy + s * 0.22f))
        }

        TalentIcon.BARRELS -> {
            val barrelW = s * 0.13f
            val barrelH = s * 0.42f
            drawRoundRect(
                white,
                Offset(cx - s * 0.19f, cy - s * 0.2f),
                Size(barrelW, barrelH),
                CornerRadius(s * 0.045f)
            )
            drawRoundRect(
                white,
                Offset(cx + s * 0.06f, cy - s * 0.2f),
                Size(barrelW, barrelH),
                CornerRadius(s * 0.045f)
            )
            drawCircle(accent, s * 0.035f, Offset(cx - s * 0.125f, cy - s * 0.24f))
            drawCircle(accent, s * 0.035f, Offset(cx + s * 0.125f, cy - s * 0.24f))
            drawRoundRect(
                accent.copy(alpha = 0.9f),
                Offset(cx - s * 0.19f, cy + s * 0.08f),
                Size(s * 0.38f, s * 0.075f),
                CornerRadius(s * 0.03f)
            )
        }

        TalentIcon.PIERCE -> {
            drawCircle(accent, s * 0.2f, Offset(cx, cy), style = Stroke(s * 0.028f))
            drawLine(
                white,
                Offset(cx - s * 0.31f, cy + s * 0.31f),
                Offset(cx + s * 0.22f, cy - s * 0.22f),
                strokeWidth = s * 0.055f,
                cap = StrokeCap.Round
            )
            val head = Path().apply {
                moveTo(cx + s * 0.35f, cy - s * 0.35f)
                lineTo(cx + s * 0.02f, cy - s * 0.14f)
                lineTo(cx + s * 0.2f, cy - s * 0.02f)
                close()
            }
            drawPath(head, white)
        }

        TalentIcon.SLUG -> {
            drawRoundRect(
                white,
                Offset(cx - s * 0.13f, cy - s * 0.27f),
                Size(s * 0.26f, s * 0.42f),
                CornerRadius(s * 0.13f)
            )
            val tip = Path().apply {
                moveTo(cx - s * 0.13f, cy + s * 0.11f)
                lineTo(cx + s * 0.13f, cy + s * 0.11f)
                lineTo(cx, cy + s * 0.35f)
                close()
            }
            drawPath(tip, white)
            drawRoundRect(
                accent,
                Offset(cx - s * 0.13f, cy - s * 0.02f),
                Size(s * 0.26f, s * 0.06f),
                CornerRadius(s * 0.02f)
            )
            for (i in 0..1) {
                val y = cy + (i - 0.5f) * s * 0.12f
                drawLine(
                    accent.copy(alpha = 0.8f),
                    Offset(cx - s * 0.36f, y),
                    Offset(cx - s * 0.25f, y),
                    strokeWidth = s * 0.025f,
                    cap = StrokeCap.Round
                )
            }
        }

        TalentIcon.CRIT -> {
            for (i in 0 until 8) {
                val angle = i * PI.toFloat() / 4f
                val outer = if (i % 2 == 0) s * 0.34f else s * 0.25f
                drawLine(
                    if (i % 2 == 0) white else accent,
                    Offset(cx + cos(angle) * s * 0.12f, cy + sin(angle) * s * 0.12f),
                    Offset(cx + cos(angle) * outer, cy + sin(angle) * outer),
                    strokeWidth = s * 0.035f,
                    cap = StrokeCap.Round
                )
            }
            drawCircle(white, s * 0.085f, Offset(cx, cy))
            drawCircle(accent, s * 0.045f, Offset(cx, cy))
        }

        TalentIcon.CORE -> {
            drawCircle(accent.copy(alpha = 0.22f), s * 0.3f, Offset(cx, cy))
            drawCircle(accent, s * 0.19f, Offset(cx, cy), style = Stroke(s * 0.035f))
            drawCircle(white, s * 0.09f, Offset(cx, cy))
            drawCircle(accent, s * 0.045f, Offset(cx, cy))
            for (i in 0..2) {
                val angle = i * 2f * PI.toFloat() / 3f - PI.toFloat() / 2f
                drawCircle(
                    white,
                    s * 0.03f,
                    Offset(cx + cos(angle) * s * 0.29f, cy + sin(angle) * s * 0.29f)
                )
            }
        }

        TalentIcon.PLATING -> {
            val outer = hexPath(cx, cy, s * 0.33f)
            drawPath(outer, accent.copy(alpha = 0.28f))
            drawPath(outer, white, style = Stroke(s * 0.03f))
            val inner = hexPath(cx, cy, s * 0.21f)
            drawPath(inner, accent, style = Stroke(s * 0.026f))
            drawLine(
                white,
                Offset(cx - s * 0.13f, cy),
                Offset(cx + s * 0.13f, cy),
                strokeWidth = s * 0.03f,
                cap = StrokeCap.Round
            )
        }

        TalentIcon.CAPACITOR -> {
            val shield = shieldPath(cx, cy, s * 0.33f)
            drawPath(shield, white)
            drawPath(shield, accent, style = Stroke(s * 0.026f))
            val bolt = Path().apply {
                moveTo(cx + s * 0.035f, cy - s * 0.2f)
                lineTo(cx - s * 0.09f, cy + s * 0.02f)
                lineTo(cx - s * 0.01f, cy + s * 0.02f)
                lineTo(cx - s * 0.045f, cy + s * 0.21f)
                lineTo(cx + s * 0.1f, cy - s * 0.04f)
                lineTo(cx + s * 0.015f, cy - s * 0.04f)
                close()
            }
            drawPath(bolt, accent)
        }

        TalentIcon.IMPACT -> {
            for (i in 0..2) {
                drawCircle(
                    accent.copy(alpha = 0.9f - i * 0.2f),
                    s * (0.12f + i * 0.09f),
                    Offset(cx, cy),
                    style = Stroke(s * 0.026f)
                )
            }
            drawCircle(white, s * 0.075f, Offset(cx, cy))
            drawLine(
                white,
                Offset(cx + s * 0.13f, cy - s * 0.13f),
                Offset(cx + s * 0.27f, cy - s * 0.27f),
                strokeWidth = s * 0.035f,
                cap = StrokeCap.Round
            )
        }

        TalentIcon.REPAIR -> {
            drawRoundRect(
                white,
                Offset(cx - s * 0.075f, cy - s * 0.27f),
                Size(s * 0.15f, s * 0.54f),
                CornerRadius(s * 0.04f)
            )
            drawRoundRect(
                white,
                Offset(cx - s * 0.27f, cy - s * 0.075f),
                Size(s * 0.54f, s * 0.15f),
                CornerRadius(s * 0.04f)
            )
            for (i in 0..3) {
                val angle = i * PI.toFloat() / 2f + PI.toFloat() / 4f
                drawCircle(
                    accent,
                    s * 0.028f,
                    Offset(cx + cos(angle) * s * 0.31f, cy + sin(angle) * s * 0.31f)
                )
            }
        }

        TalentIcon.EMERGENCY -> {
            val shield = shieldPath(cx, cy, s * 0.33f)
            drawPath(shield, accent.copy(alpha = 0.28f))
            drawPath(shield, white, style = Stroke(s * 0.03f))
            drawRoundRect(
                white,
                Offset(cx - s * 0.035f, cy - s * 0.17f),
                Size(s * 0.07f, s * 0.22f),
                CornerRadius(s * 0.03f)
            )
            drawCircle(white, s * 0.042f, Offset(cx, cy + s * 0.13f))
        }

        TalentIcon.MAGNET -> {
            drawArc(
                color = white,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(cx - s * 0.22f, cy - s * 0.28f),
                size = Size(s * 0.44f, s * 0.44f),
                style = Stroke(width = s * 0.12f, cap = StrokeCap.Butt)
            )
            drawLine(
                white,
                Offset(cx - s * 0.16f, cy - s * 0.06f),
                Offset(cx - s * 0.16f, cy + s * 0.23f),
                strokeWidth = s * 0.12f,
                cap = StrokeCap.Butt
            )
            drawLine(
                white,
                Offset(cx + s * 0.16f, cy - s * 0.06f),
                Offset(cx + s * 0.16f, cy + s * 0.23f),
                strokeWidth = s * 0.12f,
                cap = StrokeCap.Butt
            )
            drawRoundRect(
                accent,
                Offset(cx - s * 0.22f, cy + s * 0.14f),
                Size(s * 0.12f, s * 0.12f),
                CornerRadius(s * 0.02f)
            )
            drawRoundRect(
                accent,
                Offset(cx + s * 0.1f, cy + s * 0.14f),
                Size(s * 0.12f, s * 0.12f),
                CornerRadius(s * 0.02f)
            )
        }

        TalentIcon.SALVAGE -> {
            drawRoundRect(
                accent.copy(alpha = 0.25f),
                Offset(cx - s * 0.28f, cy - s * 0.24f),
                Size(s * 0.56f, s * 0.48f),
                CornerRadius(s * 0.06f)
            )
            drawRoundRect(
                white,
                Offset(cx - s * 0.28f, cy - s * 0.24f),
                Size(s * 0.56f, s * 0.48f),
                CornerRadius(s * 0.06f),
                style = Stroke(s * 0.03f)
            )
            drawLine(
                white,
                Offset(cx - s * 0.28f, cy - s * 0.03f),
                Offset(cx + s * 0.28f, cy - s * 0.03f),
                strokeWidth = s * 0.03f
            )
            drawLine(
                accent,
                Offset(cx - s * 0.2f, cy - s * 0.24f),
                Offset(cx + s * 0.02f, cy + s * 0.24f),
                strokeWidth = s * 0.055f,
                cap = StrokeCap.Round
            )
            drawCircle(white, s * 0.035f, Offset(cx - s * 0.1f, cy + s * 0.12f))
        }

        TalentIcon.BOMB -> {
            drawCircle(white, s * 0.25f, Offset(cx - s * 0.03f, cy + s * 0.06f))
            drawCircle(accent.copy(alpha = 0.8f), s * 0.08f, Offset(cx - s * 0.13f, cy - s * 0.03f))
            drawLine(
                white,
                Offset(cx + s * 0.12f, cy - s * 0.2f),
                Offset(cx + s * 0.25f, cy - s * 0.33f),
                strokeWidth = s * 0.04f,
                cap = StrokeCap.Round
            )
            drawCircle(accent, s * 0.045f, Offset(cx + s * 0.27f, cy - s * 0.35f))
        }

        TalentIcon.STAR -> {
            val star = starPath(cx, cy, s * 0.35f, s * 0.09f)
            drawPath(star, accent.copy(alpha = 0.28f))
            drawPath(star, white, style = Stroke(s * 0.025f))
            drawCircle(white, s * 0.055f, Offset(cx, cy))
        }

        TalentIcon.GOLDEN_MAGNET -> {
            drawArc(
                color = white,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(cx - s * 0.22f, cy - s * 0.24f),
                size = Size(s * 0.44f, s * 0.44f),
                style = Stroke(width = s * 0.12f, cap = StrokeCap.Butt)
            )
            drawLine(
                white,
                Offset(cx - s * 0.16f, cy - s * 0.02f),
                Offset(cx - s * 0.16f, cy + s * 0.23f),
                strokeWidth = s * 0.12f,
                cap = StrokeCap.Butt
            )
            drawLine(
                white,
                Offset(cx + s * 0.16f, cy - s * 0.02f),
                Offset(cx + s * 0.16f, cy + s * 0.23f),
                strokeWidth = s * 0.12f,
                cap = StrokeCap.Butt
            )
            drawRoundRect(
                accent,
                Offset(cx - s * 0.22f, cy + s * 0.14f),
                Size(s * 0.12f, s * 0.12f),
                CornerRadius(s * 0.02f)
            )
            drawRoundRect(
                accent,
                Offset(cx + s * 0.1f, cy + s * 0.14f),
                Size(s * 0.12f, s * 0.12f),
                CornerRadius(s * 0.02f)
            )
            val sparkle = starPath(cx + s * 0.25f, cy - s * 0.27f, s * 0.13f, s * 0.035f)
            drawPath(sparkle, Color(0xFFFFE082))
        }
    }
}

private fun hexPath(cx: Float, cy: Float, radius: Float): Path = Path().apply {
    for (i in 0 until 6) {
        val angle = i * PI.toFloat() / 3f - PI.toFloat() / 2f
        val x = cx + cos(angle) * radius
        val y = cy + sin(angle) * radius
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private fun shieldPath(cx: Float, cy: Float, radius: Float): Path = Path().apply {
    moveTo(cx, cy - radius * 0.95f)
    lineTo(cx + radius * 0.72f, cy - radius * 0.5f)
    lineTo(cx + radius * 0.56f, cy + radius * 0.46f)
    lineTo(cx, cy + radius * 1.02f)
    lineTo(cx - radius * 0.56f, cy + radius * 0.46f)
    lineTo(cx - radius * 0.72f, cy - radius * 0.5f)
    close()
}

private fun starPath(cx: Float, cy: Float, outer: Float, inner: Float): Path = Path().apply {
    for (i in 0 until 8) {
        val angle = i * PI.toFloat() / 4f - PI.toFloat() / 2f
        val radius = if (i % 2 == 0) outer else inner
        val x = cx + cos(angle) * radius
        val y = cy + sin(angle) * radius
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}
