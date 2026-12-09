package com.example.data

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SoundEffectsManager(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var toneGenerator: ToneGenerator? = null

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var hapticsEnabled: Boolean = true

    private fun getToneGenerator(): ToneGenerator? {
        if (toneGenerator == null) {
            toneGenerator = runCatching {
                ToneGenerator(AudioManager.STREAM_MUSIC, 65)
            }.getOrNull()
        }
        return toneGenerator
    }

    private fun vibrate(durationMs: Long) {
        if (!hapticsEnabled) return
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(
                    VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(durationMs)
            }
        }
    }

    private fun playTone(tone: Int, durationMs: Int) {
        if (!soundEnabled) return
        runCatching {
            getToneGenerator()?.startTone(tone, durationMs)
        }
    }

    fun playDiceRoll() {
        vibrate(25L)
        if (!soundEnabled) return
        scope.launch {
            playTone(ToneGenerator.TONE_PROP_BEEP, 35)
            delay(55)
            playTone(ToneGenerator.TONE_PROP_ACK, 40)
        }
    }

    fun playPawnStep() {
        playTone(ToneGenerator.TONE_PROP_BEEP, 28)
    }

    fun playCapture() {
        vibrate(60L)
        if (!soundEnabled) return
        scope.launch {
            playTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 90)
            delay(100)
            playTone(ToneGenerator.TONE_PROP_BEEP2, 110)
        }
    }

    fun playLadderClimb() {
        vibrate(40L)
        if (!soundEnabled) return
        scope.launch {
            playTone(ToneGenerator.TONE_DTMF_1, 60)
            delay(70)
            playTone(ToneGenerator.TONE_DTMF_5, 60)
            delay(70)
            playTone(ToneGenerator.TONE_DTMF_9, 100)
        }
    }

    fun playSnakeBite() {
        vibrate(75L)
        if (!soundEnabled) return
        scope.launch {
            playTone(ToneGenerator.TONE_DTMF_9, 75)
            delay(85)
            playTone(ToneGenerator.TONE_DTMF_4, 75)
            delay(85)
            playTone(ToneGenerator.TONE_DTMF_1, 130)
        }
    }

    fun playWheelTick() {
        playTone(ToneGenerator.TONE_PROP_BEEP, 20)
    }

    fun playVictory() {
        vibrate(120L)
        if (!soundEnabled) return
        scope.launch {
            playTone(ToneGenerator.TONE_DTMF_5, 90)
            delay(100)
            playTone(ToneGenerator.TONE_DTMF_8, 90)
            delay(100)
            playTone(ToneGenerator.TONE_DTMF_D, 180)
        }
    }

    fun release() {
        runCatching { toneGenerator?.release() }
        toneGenerator = null
    }
}
