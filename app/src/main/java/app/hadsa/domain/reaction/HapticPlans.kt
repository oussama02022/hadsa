package app.hadsa.domain.reaction

import app.hadsa.domain.HapticPlan

/** يحوّل نبضة مجرّدة إلى خطة اهتزاز نقية (تُنفَّذ على الجهاز في طبقة المنصة). */
fun hapticPlanFor(kind: HapticKind): HapticPlan = when (kind) {
    HapticKind.Tick -> HapticPlan.OneShot(durationMs = 12, amplitude = 90)
    HapticKind.Soft -> HapticPlan.OneShot(durationMs = 25, amplitude = 60)
    HapticKind.Success -> HapticPlan.Waveform(listOf(0L, 40L, 60L, 80L))
    HapticKind.Fail -> HapticPlan.Waveform(listOf(0L, 70L, 50L, 70L))
}
