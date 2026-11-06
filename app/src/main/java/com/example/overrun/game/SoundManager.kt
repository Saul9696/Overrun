package com.example.overrun.game

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import com.example.overrun.R
import kotlin.random.Random

class SoundManager(private val context: Context) {
    private val soundPool: SoundPool
    private val shootId: Int
    private val hitId: Int
    private val explosionId: Int
    private val powerupId: Int
    private val bossHitId: Int
    private val victoryId: Int

    private var bgmPlayer: MediaPlayer? = null
    private var bossMusicPlayer: MediaPlayer? = null
    private var bgmActive = false
    private var bossActive = false
    private var paused = false

    var muted: Boolean = false
        private set

    private var sfxVolume = 1f
    private var musicVolume = 0.25f

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(8)
            .setAudioAttributes(attrs)
            .build()

        shootId = soundPool.load(context, R.raw.shoot, 1)
        hitId = soundPool.load(context, R.raw.hit, 1)
        explosionId = soundPool.load(context, R.raw.explosion, 1)
        powerupId = soundPool.load(context, R.raw.powerup, 1)
        bossHitId = soundPool.load(context, R.raw.boss_hit, 1)
        victoryId = soundPool.load(context, R.raw.victory, 1)
    }

    fun setMuted(m: Boolean) {
        muted = m
        applyMusicVolume()
    }

    fun toggleMute() = setMuted(!muted)

    fun setMusicVolume(volume: Float) {
        musicVolume = volume.coerceIn(0f, 1f)
        applyMusicVolume()
    }

    fun setSfxVolume(volume: Float) {
        sfxVolume = volume.coerceIn(0f, 1f)
    }

    private fun applyMusicVolume() {
        val vol = if (muted) 0f else musicVolume
        bgmPlayer?.setVolume(vol, vol)
        bossMusicPlayer?.setVolume(vol, vol)
    }

    private fun playSfx(id: Int, vol: Float = 1f, pitchVariation: Float = 0f) {
        if (muted || paused) return
        val scaled = (vol * sfxVolume).coerceIn(0f, 1f)
        if (scaled <= 0f) return
        val rate = 1f + (Random.nextFloat() * 2f - 1f) * pitchVariation
        soundPool.play(id, scaled, scaled, 1, 0, rate)
    }

    fun shoot() = playSfx(shootId, 0.42f, 0.05f)
    fun hit() = playSfx(hitId, 0.35f, 0.12f)
    fun explosion() = playSfx(explosionId, 0.5f, 0.08f)
    fun smallExplosion() = playSfx(explosionId, 0.26f, 0.18f)
    fun powerup() = playSfx(powerupId, 0.4f)
    fun bossHit() = playSfx(bossHitId, 0.4f, 0.1f)
    fun victory() = playSfx(victoryId, 0.8f)

    private fun createMusicPlayer(resId: Int): MediaPlayer? {
        return runCatching {
            MediaPlayer.create(context, resId).apply {
                isLooping = true
                val vol = if (muted) 0f else musicVolume
                setVolume(vol, vol)
            }
        }.getOrNull()
    }

    fun startBgm() {
        bgmActive = true
        stopBossMusic()
        if (paused) return
        val player = bgmPlayer ?: createMusicPlayer(R.raw.bgm_loop)?.also { bgmPlayer = it } ?: return
        if (!player.isPlaying) {
            player.start()
            applyMusicVolume()
        }
    }

    fun stopBgm() {
        bgmActive = false
        bgmPlayer?.let { player ->
            if (player.isPlaying) player.pause()
            player.seekTo(0)
        }
    }

    fun startBossMusic() {
        bossActive = true
        stopBgm()
        if (paused) return
        val player = bossMusicPlayer ?: createMusicPlayer(R.raw.boss_music)?.also { bossMusicPlayer = it } ?: return
        if (!player.isPlaying) {
            player.start()
            applyMusicVolume()
        }
    }

    fun stopBossMusic() {
        bossActive = false
        bossMusicPlayer?.let { player ->
            if (player.isPlaying) player.pause()
            player.seekTo(0)
        }
    }

    fun pauseAll() {
        if (paused) return
        paused = true
        bgmPlayer?.let { if (it.isPlaying) it.pause() }
        bossMusicPlayer?.let { if (it.isPlaying) it.pause() }
        soundPool.autoPause()
    }

    fun resumeAll() {
        if (!paused) return
        paused = false
        soundPool.autoResume()
        if (bgmActive) {
            val player = bgmPlayer ?: createMusicPlayer(R.raw.bgm_loop)?.also { bgmPlayer = it }
            if (player != null && !player.isPlaying) player.start()
        }
        if (bossActive) {
            val player = bossMusicPlayer ?: createMusicPlayer(R.raw.boss_music)?.also { bossMusicPlayer = it }
            if (player != null && !player.isPlaying) player.start()
        }
        applyMusicVolume()
    }

    fun release() {
        bgmActive = false
        bossActive = false
        bgmPlayer?.release()
        bgmPlayer = null
        bossMusicPlayer?.release()
        bossMusicPlayer = null
        soundPool.release()
    }
}
