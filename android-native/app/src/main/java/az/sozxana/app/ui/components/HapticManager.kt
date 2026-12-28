package az.sozxana.app.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View

/**
 * Reliable haptic feedback engine tuned for Android 8–15 and Xiaomi/POCO HyperOS/MIUI.
 * Uses explicit one-shot / waveform VibrationEffects with USAGE_MEDIA (API 33+) and
 * USAGE_GAME AudioAttributes (API 26–32) so in-app tactile feedback is not silently
 * suppressed when system touch-feedback is muted.
 */
object HapticManager {

    fun keyTap(context: Context, view: View?, enabled: Boolean) {
        if (!enabled) return
        vibrateOneShot(context, view, durationMs = 18L, amplitude = 135)
    }

    fun deleteTick(context: Context, view: View?, enabled: Boolean) {
        if (!enabled) return
        vibrateOneShot(context, view, durationMs = 14L, amplitude = 115)
    }

    fun cellSelect(context: Context, view: View?, enabled: Boolean) {
        if (!enabled) return
        vibrateOneShot(context, view, durationMs = 12L, amplitude = 95)
    }

    fun toggleConfirm(context: Context, view: View?, enabled: Boolean) {
        if (!enabled) return
        vibrateOneShot(context, view, durationMs = 22L, amplitude = 160)
    }

    fun wordSuccess(context: Context, view: View?, enabled: Boolean) {
        if (!enabled) return
        vibrateWaveform(
            context = context,
            view = view,
            timings = longArrayOf(0L, 18L, 48L, 26L),
            amplitudes = intArrayOf(0, 145, 0, 200)
        )
    }

    fun errorBump(context: Context, view: View?, enabled: Boolean) {
        if (!enabled) return
        vibrateWaveform(
            context = context,
            view = view,
            timings = longArrayOf(0L, 24L, 42L, 30L),
            amplitudes = intArrayOf(0, 165, 0, 185)
        )
    }

    private fun resolveVibrator(context: Context): Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    private fun dispatchEffect(vibrator: Vibrator, effect: VibrationEffect) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val attrs = VibrationAttributes.Builder()
                .setUsage(VibrationAttributes.USAGE_MEDIA)
                .build()
            vibrator.vibrate(effect, attrs)
        } else {
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            @Suppress("DEPRECATION")
            vibrator.vibrate(effect, audioAttrs)
        }
    }

    private fun vibrateOneShot(context: Context, view: View?, durationMs: Long, amplitude: Int) {
        runCatching {
            val vibrator = resolveVibrator(context)
            if (vibrator == null || !vibrator.hasVibrator()) {
                view?.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                return
            }
            val safeAmp = if (vibrator.hasAmplitudeControl()) {
                amplitude.coerceIn(1, 255)
            } else {
                VibrationEffect.DEFAULT_AMPLITUDE
            }
            dispatchEffect(vibrator, VibrationEffect.createOneShot(durationMs, safeAmp))
        }.onFailure {
            runCatching { view?.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) }
        }
    }

    private fun vibrateWaveform(
        context: Context,
        view: View?,
        timings: LongArray,
        amplitudes: IntArray
    ) {
        runCatching {
            val vibrator = resolveVibrator(context)
            if (vibrator == null || !vibrator.hasVibrator()) {
                view?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                return
            }
            val effect = if (vibrator.hasAmplitudeControl()) {
                VibrationEffect.createWaveform(timings, amplitudes, -1)
            } else {
                VibrationEffect.createWaveform(timings, -1)
            }
            dispatchEffect(vibrator, effect)
        }.onFailure {
            runCatching { view?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) }
        }
    }
}
