package com.example.myapplication

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool

class SoundManager(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null
    private var soundPool: SoundPool? = null
    private var crashSoundId = 0
    private var fuelSoundId = 0

    init {
        try {
            setupSoundPool()
            setupBackgroundMusic()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun setupSoundPool() {
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        soundPool = SoundPool.Builder()
            .setMaxStreams(5)
            .setAudioAttributes(audioAttributes)
            .build()

        // Load sound effects (placeholder - you would load actual sound files)
        // crashSoundId = soundPool?.load(context, R.raw.crash_sound, 1) ?: 0
        // fuelSoundId = soundPool?.load(context, R.raw.fuel_sound, 1) ?: 0
    }

    private fun setupBackgroundMusic() {
        try {
            // mediaPlayer = MediaPlayer.create(context, R.raw.background_music)
            // mediaPlayer?.isLooping = true
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun playBackgroundMusic() {
        try {
            mediaPlayer?.start()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun pauseBackgroundMusic() {
        try {
            mediaPlayer?.pause()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun stopBackgroundMusic() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.prepare()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun playCrashSound() {
        try {
            if (crashSoundId != 0) {
                soundPool?.play(crashSoundId, 1.0f, 1.0f, 1, 0, 1.0f)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun playFuelSound() {
        try {
            if (fuelSoundId != 0) {
                soundPool?.play(fuelSoundId, 1.0f, 1.0f, 1, 0, 1.0f)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun release() {
        mediaPlayer?.release()
        mediaPlayer = null
        soundPool?.release()
        soundPool = null
    }
}
