package id.my.cryptbrn.edgeflow.service.overlay

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.HapticFeedbackConstants
import android.view.View
import id.my.cryptbrn.edgeflow.R
import id.my.cryptbrn.edgeflow.domain.model.AppSettings
import id.my.cryptbrn.edgeflow.domain.model.VibrationMode

internal class GestureTone(context: Context) {
    private val appContext: Context = context.applicationContext
    private val soundPool = SoundPool
        .Builder()
        .setMaxStreams(2)
        .setAudioAttributes(
            AudioAttributes
                .Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        ).build()
    private val vibrator = appContext.getSystemService(Vibrator::class.java)
    private var popSound = 0
    private var sound = true
    private var vibration = VibrationMode.Haptic

    init {
        popSound = soundPool.load(appContext, R.raw.pop, 1)
    }

    fun configure(settings: AppSettings) {
        sound = settings.sound
        vibration = settings.vibration
    }

    fun tick(view: View) {
        buzz(view, 20L, HapticFeedbackConstants.CLOCK_TICK)
    }

    fun pop(view: View) {
        var constant = HapticFeedbackConstants.KEYBOARD_TAP
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            constant = HapticFeedbackConstants.GESTURE_END
        }
        buzz(view, 45L, constant)
        if (sound) {
            soundPool.play(popSound, 0.8f, 0.8f, 1, 0, 1f)
        }
    }

    fun release() {
        soundPool.release()
    }

    private fun buzz(view: View, strongMs: Long, constant: Int) {
        if (vibration == VibrationMode.Off) {
            return
        }
        if (vibration == VibrationMode.Haptic) {
            view.performHapticFeedback(constant)
            return
        }
        val device = vibrator
        if (device != null && device.hasVibrator()) {
            device.vibrate(
                VibrationEffect.createOneShot(strongMs, VibrationEffect.DEFAULT_AMPLITUDE),
            )
        }
    }
}
