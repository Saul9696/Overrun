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
    private val beamChargeId: Int
    private val beamFireId: Int
    private val bombId: Int
    private val warpId: Int

    /** The three looping music tracks. Only one plays at a time. */
    private enum class Music(val resId: Int) {
        MENU(R.raw.music_menu),
        STAGE(R.raw.music_stage),
        BOSS(R.raw.music_boss)
    }

    private val players = mutableMapOf<Music, MediaPlayer>()
    private var current: Music? = null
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
        beamChargeId = soundPool.load(context, R.raw.sfx_beam_charge, 1)
        beamFireId = soundPool.load(context, R.raw.sfx_beam_fire, 1)
        bombId = soundPool.load(context, R.raw.sfx_bomb, 1)
        warpId = soundPool.load(context, R.raw.sfx_warp, 1)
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
        players.values.forEach { it.setVolume(vol, vol) }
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
    fun beamCharge() = playSfx(beamChargeId, 0.5f)
    fun beamFire() = playSfx(beamFireId, 0.65f)
    fun bomb() = playSfx(bombId, 0.75f)
    fun warp() = playSfx(warpId, 0.85f)

    private fun player(track: Music): MediaPlayer? = players[track] ?: runCatching {
        MediaPlayer.create(context, track.resId).apply {
            isLooping = true
            val vol = if (muted) 0f else musicVolume
            setVolume(vol, vol)
        }
    }.getOrNull()?.also { players[track] = it }

    /** Switches to [track], stopping whatever else was playing. Does nothing if it is already on. */
    private fun play(track: Music) {
        if (current == track && players[track]?.isPlaying == true) return
        current?.takeIf { it != track }?.let { stop(it) }
        current = track
        if (paused) return
        val p = player(track) ?: return
        if (!p.isPlaying) p.start()
        applyMusicVolume()
    }

    private fun stop(track: Music) {
        players[track]?.let {
            if (it.isPlaying) it.pause()
            it.seekTo(0)
        }
        if (current == track) current = null
    }

    fun startMenuMusic() = play(Music.MENU)
    fun startBgm() = play(Music.STAGE)
    fun stopBgm() = stop(Music.STAGE)
    fun startBossMusic() = play(Music.BOSS)
    fun stopBossMusic() = stop(Music.BOSS)

    fun pauseAll() {
        if (paused) return
        paused = true
        players.values.forEach { if (it.isPlaying) it.pause() }
        soundPool.autoPause()
    }

    fun resumeAll() {
        if (!paused) return
        paused = false
        soundPool.autoResume()
        current?.let { track -> player(track)?.let { if (!it.isPlaying) it.start() } }
        applyMusicVolume()
    }

    fun release() {
        current = null
        players.values.forEach { it.release() }
        players.clear()
        soundPool.release()
    }
}
