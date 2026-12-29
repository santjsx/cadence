package com.tracker2027.core.haptics

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

enum class FeedbackKind { TAP_ON, TAP_OFF, GREEN_DAY, WARNING }

@Singleton
class FeedbackEngine @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    fun play(kind: FeedbackKind, soundEnabled: Boolean) {
        triggerHaptic(kind)
        if (soundEnabled) triggerTone(kind)
    }

    private fun triggerHaptic(kind: FeedbackKind) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        runCatching {
            when (kind) {
                FeedbackKind.TAP_ON -> vib.vibrate(VibrationEffect.createOneShot(12, 95))
                FeedbackKind.TAP_OFF -> vib.vibrate(VibrationEffect.createOneShot(8, 55))
                FeedbackKind.GREEN_DAY -> vib.vibrate(
                    VibrationEffect.createWaveform(longArrayOf(0, 14, 42, 22), intArrayOf(0, 120, 0, 180), -1)
                )
                FeedbackKind.WARNING -> vib.vibrate(
                    VibrationEffect.createWaveform(longArrayOf(0, 18, 28, 18), intArrayOf(0, 160, 0, 160), -1)
                )
            }
        }
    }

    private val toneGenerator: ToneGenerator? by lazy {
        runCatching { ToneGenerator(AudioManager.STREAM_SYSTEM, 22) }.getOrNull()
    }

    private fun triggerTone(kind: FeedbackKind) {
        runCatching {
            val tone = toneGenerator ?: return
            val code = when (kind) {
                FeedbackKind.TAP_ON -> ToneGenerator.TONE_PROP_BEEP
                FeedbackKind.TAP_OFF -> ToneGenerator.TONE_PROP_ACK
                FeedbackKind.GREEN_DAY -> ToneGenerator.TONE_PROP_BEEP2
                FeedbackKind.WARNING -> ToneGenerator.TONE_SUP_ERROR
            }
            tone.startTone(code, 55)
        }
    }
}
