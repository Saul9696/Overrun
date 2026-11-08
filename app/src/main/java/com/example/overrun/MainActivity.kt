package com.example.overrun

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelProvider
import com.example.overrun.game.GamePhase
import com.example.overrun.game.GameViewModel
import com.example.overrun.game.endingPages
import com.example.overrun.ui.screens.EndCard
import com.example.overrun.ui.screens.drawEndingScene
import com.example.overrun.ui.screens.WarpScene
import com.example.overrun.ui.screens.introPages
import com.example.overrun.ui.screens.GameOverScreen
import com.example.overrun.ui.screens.GameScreen
import com.example.overrun.ui.screens.LevelCompleteScreen
import com.example.overrun.ui.components.LocalReduceMotion
import com.example.overrun.ui.screens.LaunchFlashColor
import com.example.overrun.ui.screens.LevelSelectScreen
import com.example.overrun.ui.screens.SettingsScreen
import com.example.overrun.ui.screens.StartScreen
import com.example.overrun.ui.screens.StoryScreen
import com.example.overrun.ui.theme.OverrunTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var viewModel: GameViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel = ViewModelProvider(this)[GameViewModel::class.java]
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                viewModel.onAppForeground()
            }

            override fun onStop(owner: LifecycleOwner) {
                viewModel.onAppBackground()
            }
        })
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            OverrunTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    OverrunApp(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun OverrunApp(viewModel: GameViewModel) {
    val state = viewModel.state
    val scope = rememberCoroutineScope()
    var introPlayed by rememberSaveable { mutableStateOf(false) }
    val launchFlash = remember { Animatable(0f) }
    val flashInto: (() -> Unit) -> Unit = { start ->
        scope.launch {
            launchFlash.snapTo(1f)
            start()
            launchFlash.animateTo(0f, tween(550))
        }
    }

    CompositionLocalProvider(LocalReduceMotion provides state.reduceMotion) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (state.phase) {
                GamePhase.STORY -> StoryScreen(
                    bubbleIndex = state.storyBubbleIndex,
                    pages = introPages,
                    onNext = viewModel::onAdvanceStory,
                    onSkip = viewModel::onSkipStory
                )
                GamePhase.START -> StartScreen(
                    onPlay = { flashInto(viewModel::onStartGame) },
                    onEndless = { flashInto(viewModel::onStartEndless) },
                    endlessBest = state.endlessBestScore,
                    endlessBestStage = state.endlessBestStage,
                    onSettings = viewModel::onOpenSettings,
                    playIntro = !introPlayed,
                    onIntroFinished = { introPlayed = true },
                    onLaunchStart = viewModel::onLaunch
                )
                GamePhase.LEVEL_SELECT -> LevelSelectScreen(
                    bestScores = state.bestScores,
                    bestStars = state.bestStars,
                    bestCombos = state.bestCombos,
                    bestTimes = state.bestTimes,
                    lastCompletedLevel = state.lastCompletedLevel,
                    onLevelSelect = viewModel::selectLevel,
                    onBack = viewModel::onBackToStart,
                    onResetProgress = viewModel::resetProgress,
                    onSettings = viewModel::onOpenSettings
                )
                GamePhase.SETTINGS -> SettingsScreen(
                    soundMuted = state.soundMuted,
                    musicVolume = state.musicVolume,
                    sfxVolume = state.sfxVolume,
                    reduceMotion = state.reduceMotion,
                    screenShakeEnabled = state.screenShakeEnabled,
                    hapticsEnabled = state.hapticsEnabled,
                    largeHudText = state.largeHudText,
                    onToggleSound = viewModel::onToggleMute,
                    onMusicVolumeChange = viewModel::onSetMusicVolume,
                    onSfxVolumeChange = viewModel::onSetSfxVolume,
                    onToggleReduceMotion = viewModel::onToggleReduceMotion,
                    onToggleScreenShake = viewModel::onToggleScreenShake,
                    onToggleHaptics = viewModel::onToggleHaptics,
                    onToggleLargeHudText = viewModel::onToggleLargeHudText,
                    onBack = viewModel::onCloseSettings
                )
                GamePhase.PLAYING -> GameScreen(
                    state = state,
                    onPlayerMove = viewModel::onPlayerMove,
                    onTogglePause = viewModel::onTogglePause,
                    onToggleMute = viewModel::onToggleMute,
                    onOpenSettings = viewModel::onOpenSettings,
                    onUseBomb = viewModel::onUseBomb,
                    onChooseTalent = viewModel::onChooseTalent,
                    onQuitToMenu = viewModel::onQuitToMenu,
                    tick = viewModel::tick
                )
                GamePhase.LEVEL_COMPLETE -> LevelCompleteScreen(
                    level = state.currentLevel,
                    score = state.score,
                    bestScore = state.bestScores[state.currentLevel - 1],
                    bestTime = state.bestTimes[state.currentLevel - 1],
                    bestCombo = state.bestCombo,
                    timeSec = state.survivalTimeSec,
                    perfect = state.perfectClear,
                    stars = state.earnedStars,
                    hasNextLevel = state.currentLevel < 5,
                    onNextLevel = viewModel::onNextLevel,
                    onContinueEnding = viewModel::onStartEnding,
                    onRetry = viewModel::onRetry,
                    onMainMenu = viewModel::onMainMenu
                )
                GamePhase.ENDING -> if (state.storyBubbleIndex < endingPages.size) {
                    StoryScreen(
                        bubbleIndex = state.storyBubbleIndex,
                        pages = endingPages,
                        onNext = viewModel::onAdvanceEnding,
                        onSkip = viewModel::onSkipEnding,
                        finalHint = "TAP TO CONTINUE",
                        skipLabel = "SKIP",
                        drawScene = { index, time, x, y -> drawEndingScene(index, time, x, y) }
                    )
                } else {
                    EndCard(onMainMenu = viewModel::onBackToStart)
                }
                GamePhase.WARP -> WarpScene(onFinished = viewModel::onWarpFinished)
                GamePhase.GAME_OVER -> GameOverScreen(
                    level = state.currentLevel,
                    score = state.score,
                    bestCombo = state.bestCombo,
                    timeSec = state.survivalTimeSec,
                    endlessStage = if (state.endless) state.endlessStage else null,
                    endlessBest = state.endlessBestScore,
                    newBest = state.endlessNewBest,
                    onRetry = viewModel::onRetry,
                    onMainMenu = viewModel::onMainMenu
                )
            }
            if (launchFlash.value > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(launchFlash.value)
                        .background(LaunchFlashColor)
                )
            }
        }
    }
}
