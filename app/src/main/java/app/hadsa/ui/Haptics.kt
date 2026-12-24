package app.hadsa.ui

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import app.hadsa.domain.HapticPlan
import app.hadsa.domain.HapticProfile
import app.hadsa.domain.Proximity
import app.hadsa.domain.hapticPlan

/** هل الاهتزاز مفعّل في الإعدادات؟ يوفّره `MainActivity` لكل الشاشات. */
val LocalVibrationEnabled = compositionLocalOf { true }

/** جدول الاهتزاز الحالي. الافتراضي ثابت، ويتغير فقط من لوحة المعايرة في debug. */
val LocalHapticProfile = compositionLocalOf { HapticProfile.DEFAULT }

/**
 * دالة اهتزاز تحترم الإعداد. ADR-020: لا اهتزاز «قرب/ابتعاد» (مساعدة)؛ يهتز الجهاز عند الإصابة
 * الصحيحة ([Proximity.HIT]) فقط احتفالاً.
 */
@Composable
fun rememberHaptics(): (Proximity) -> Unit {
    val context = LocalContext.current
    val enabled = LocalVibrationEnabled.current
    val profile = LocalHapticProfile.current
    return remember(context, enabled, profile) {
        { proximity: Proximity ->
            if (proximity == Proximity.HIT) Haptics.play(context, hapticPlan(enabled, proximity, profile))
        }
    }
}

/** ينفّذ خطة الاهتزاز على الجهاز. لا يفعل شيئاً إن كانت null أو لا يوجد اهتزاز في الجهاز. */
object Haptics {
    fun play(context: Context, plan: HapticPlan?) {
        plan ?: return
        val vibrator = context.getSystemService(Vibrator::class.java) ?: return
        if (!vibrator.hasVibrator()) return
        val effect = when (plan) {
            is HapticPlan.OneShot -> VibrationEffect.createOneShot(plan.durationMs, plan.amplitude)
            is HapticPlan.Waveform -> VibrationEffect.createWaveform(plan.timings.toLongArray(), -1)
        }
        vibrator.vibrate(effect)
    }
}
