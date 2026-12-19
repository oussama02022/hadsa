package app.hadsa.ui

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import app.hadsa.domain.Proximity

/** اهتزاز يشتد كلما اقترب اللاعب. لا يفعل شيئاً إن لم يوجد اهتزاز في الجهاز. */
object Haptics {
    fun pulse(context: Context, proximity: Proximity) {
        val vibrator = context.getSystemService(Vibrator::class.java) ?: return
        if (!vibrator.hasVibrator()) return
        val effect = when (proximity) {
            Proximity.FAR -> VibrationEffect.createOneShot(15, 40)
            Proximity.NEAR -> VibrationEffect.createOneShot(30, 110)
            Proximity.CLOSE -> VibrationEffect.createOneShot(55, 190)
            Proximity.HIT -> VibrationEffect.createWaveform(longArrayOf(0, 40, 60, 80), -1)
        }
        vibrator.vibrate(effect)
    }
}
