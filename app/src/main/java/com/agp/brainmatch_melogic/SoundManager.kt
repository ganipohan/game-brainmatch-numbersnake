package com.agp.brainmatch_melogic

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.util.Log
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext

class SoundManager(private val context: Context) {

    private var soundPool: SoundPool? = null
    private var backgroundMusic: MediaPlayer? = null

    // Sound IDs
    private var cardFlipSound = 0
    private var matchSound = 0
    private var wrongSound = 0
    private var winSound = 0
    private var gameOverSound = 0
    private var clickSound = 0
    private var countdownSound = 0

    // Volume controls
    private var soundEnabled = true
    private var musicEnabled = true
    private var soundVolume = 0.7f
    private var musicVolume = 0.5f

    init {
        initializeSoundPool()
    }

    private fun initializeSoundPool() {
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        soundPool = SoundPool.Builder()
            .setMaxStreams(6) // Max simultaneous sounds
            .setAudioAttributes(audioAttributes)
            .build()

        // Load sound effects dari res/raw/
        cardFlipSound = soundPool?.load(context, R.raw.card_flip, 1) ?: 0
        matchSound = soundPool?.load(context, R.raw.match_success, 1) ?: 0
        wrongSound = soundPool?.load(context, R.raw.match_wrong, 1) ?: 0
        winSound = soundPool?.load(context, R.raw.level_win, 1) ?: 0
        gameOverSound = soundPool?.load(context, R.raw.game_over, 1) ?: 0
        clickSound = soundPool?.load(context, R.raw.button_click, 1) ?: 0
        countdownSound = soundPool?.load(context, R.raw.count_down_tick, 1) ?: 0
    }

    // Play sound effects
    fun playCardFlip() {
        if (soundEnabled && cardFlipSound != 0) {
            soundPool?.play(cardFlipSound, soundVolume, soundVolume, 1, 0, 1.0f)
        }
    }

    fun playMatch() {
        if (soundEnabled && matchSound != 0) {
            soundPool?.play(matchSound, soundVolume, soundVolume, 1, 0, 1.0f)
        }
    }

    fun playWrong() {
        if (soundEnabled && wrongSound != 0) {
            soundPool?.play(wrongSound, soundVolume * 0.6f, soundVolume * 0.6f, 0, 0, 1.0f)
        }
    }

    fun playWin() {
        if (soundEnabled && winSound != 0) {
            soundPool?.play(winSound, soundVolume, soundVolume, 1, 0, 1.0f)
        }
    }

    fun playGameOver() {
        if (soundEnabled && gameOverSound != 0) {
            soundPool?.play(gameOverSound, soundVolume, soundVolume, 1, 0, 1.0f)
        }
    }

    fun playClick() {
        if (soundEnabled && clickSound != 0) {
            soundPool?.play(clickSound, soundVolume * 0.5f, soundVolume * 0.5f, 0, 0, 1.0f)
        }
    }

    fun playCountdown() {
        if (soundEnabled && countdownSound != 0) {
            soundPool?.play(countdownSound, soundVolume * 0.8f, soundVolume * 0.8f, 1, 0, 1.2f)
        }
    }

    // Background music
    fun startBackgroundMusic() {
        if (!musicEnabled) return

        try {
            backgroundMusic?.release()
            backgroundMusic = MediaPlayer.create(context, R.raw.background_music)
            backgroundMusic?.apply {
                isLooping = true
                setVolume(musicVolume, musicVolume)
                start()
            }
        } catch (e: Exception) {
            Log.e("SoundManager", "Error starting music: ${e.message}")
        }
    }

    fun pauseBackgroundMusic() {
        backgroundMusic?.pause()
    }

    fun resumeBackgroundMusic() {
        if (musicEnabled) {
            backgroundMusic?.start()
        }
    }

    fun stopBackgroundMusic() {
        backgroundMusic?.stop()
        backgroundMusic?.release()
        backgroundMusic = null
    }

    // Settings
    fun setSoundEnabled(enabled: Boolean) {
        soundEnabled = enabled
    }

    fun setMusicEnabled(enabled: Boolean) {
        musicEnabled = enabled
        if (enabled) {
            startBackgroundMusic()
        } else {
            stopBackgroundMusic()
        }
    }

    fun setSoundVolume(volume: Float) {
        soundVolume = volume.coerceIn(0f, 1f)
    }

    fun setMusicVolume(volume: Float) {
        musicVolume = volume.coerceIn(0f, 1f)
        backgroundMusic?.setVolume(musicVolume, musicVolume)
    }

    // Cleanup
    fun release() {
        soundPool?.release()
        soundPool = null
        stopBackgroundMusic()
    }
}

class AudioPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("AudioPrefs", Context.MODE_PRIVATE)

    fun isSoundEnabled(): Boolean = prefs.getBoolean("sound_enabled", true)
    fun isMusicEnabled(): Boolean = prefs.getBoolean("music_enabled", true)
    fun getSoundVolume(): Float = prefs.getFloat("sound_volume", 0.7f)
    fun getMusicVolume(): Float = prefs.getFloat("music_volume", 0.5f)

    fun setSoundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("sound_enabled", enabled).apply()
    }

    fun setMusicEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("music_enabled", enabled).apply()
    }

    fun setSoundVolume(volume: Float) {
        prefs.edit().putFloat("sound_volume", volume).apply()
    }

    fun setMusicVolume(volume: Float) {
        prefs.edit().putFloat("music_volume", volume).apply()
    }
}

@Composable
fun rememberSoundManager(): SoundManager {
    val context = LocalContext.current
    val soundManager = remember { SoundManager(context) }

    DisposableEffect(Unit) {
        onDispose {
            soundManager.release()
        }
    }

    return soundManager
}