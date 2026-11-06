package com.example.overrun.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.overrun.ui.components.SpaceBackground
import com.example.overrun.ui.components.arcadeButton
import kotlin.math.roundToInt

private val settingsAccent = Color(0xFF42A5F5)

@Composable
fun SettingsScreen(
    soundMuted: Boolean,
    musicVolume: Float,
    sfxVolume: Float,
    reduceMotion: Boolean,
    screenShakeEnabled: Boolean,
    hapticsEnabled: Boolean,
    largeHudText: Boolean,
    onToggleSound: () -> Unit,
    onMusicVolumeChange: (Float) -> Unit,
    onSfxVolumeChange: (Float) -> Unit,
    onToggleReduceMotion: () -> Unit,
    onToggleScreenShake: () -> Unit,
    onToggleHaptics: () -> Unit,
    onToggleLargeHudText: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    Box(modifier = Modifier.fillMaxSize()) {
        SpaceBackground(
            modifier = Modifier.fillMaxSize(),
            gradientColors = listOf(Color(0xFF0D1117), Color(0xFF1A237E), Color(0xFF000000))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "SETTINGS",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = settingsAccent
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Tune the experience",
                fontSize = 13.sp,
                color = Color(0xFF81D4FA).copy(alpha = 0.7f)
            )
            Spacer(modifier = Modifier.height(20.dp))

            SettingsSection(title = "AUDIO") {
                SettingSwitchRow(
                    title = "Sound",
                    subtitle = if (soundMuted) "All audio muted" else "Music and effects enabled",
                    checked = !soundMuted,
                    onCheckedChange = onToggleSound
                )
                SettingSliderRow(
                    title = "Music volume",
                    value = musicVolume,
                    enabled = !soundMuted,
                    onValueChange = onMusicVolumeChange
                )
                SettingSliderRow(
                    title = "Effects volume",
                    value = sfxVolume,
                    enabled = !soundMuted,
                    onValueChange = onSfxVolumeChange
                )
            }

            SettingsSection(title = "ACCESSIBILITY") {
                SettingSwitchRow(
                    title = "Reduce motion",
                    subtitle = "Calms background drift, parallax, and shake",
                    checked = reduceMotion,
                    onCheckedChange = onToggleReduceMotion
                )
                SettingSwitchRow(
                    title = "Screen shake",
                    subtitle = if (reduceMotion) "Disabled while Reduce motion is on" else "Camera shake on impacts",
                    checked = screenShakeEnabled && !reduceMotion,
                    enabled = !reduceMotion,
                    onCheckedChange = onToggleScreenShake
                )
                SettingSwitchRow(
                    title = "Haptics",
                    subtitle = "Vibration feedback on hits and bombs",
                    checked = hapticsEnabled,
                    onCheckedChange = onToggleHaptics
                )
                SettingSwitchRow(
                    title = "Larger HUD text",
                    subtitle = "Increase in-game HUD text size",
                    checked = largeHudText,
                    onCheckedChange = onToggleLargeHudText
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onBack,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF37474F)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .arcadeButton(RoundedCornerShape(12.dp))
            ) {
                Text(text = "Back", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(
            text = title,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = settingsAccent.copy(alpha = 0.8f),
            modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xCC141B2D))
                .padding(horizontal = 16.dp, vertical = 4.dp),
            content = content
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: () -> Unit,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = if (enabled) 1f else 0.4f)
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = Color.White.copy(alpha = if (enabled) 0.55f else 0.3f)
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = { onCheckedChange() },
            enabled = enabled,
            modifier = Modifier.semantics { contentDescription = title }
        )
    }
}

@Composable
private fun SettingSliderRow(
    title: String,
    value: Float,
    enabled: Boolean,
    onValueChange: (Float) -> Unit
) {
    val percent = (value * 100f).roundToInt()
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = if (enabled) 1f else 0.4f)
            )
            Text(
                text = "$percent%",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = settingsAccent.copy(alpha = if (enabled) 1f else 0.4f)
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            valueRange = 0f..1f,
            modifier = Modifier.semantics {
                contentDescription = "$title $percent percent"
            }
        )
    }
}
