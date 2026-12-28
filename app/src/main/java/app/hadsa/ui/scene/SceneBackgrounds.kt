package app.hadsa.ui.scene

import androidx.annotation.DrawableRes
import app.hadsa.R

/**
 * خلفيات الفصول للمشاهد: اسم في `scene.params.bg` ← مورد. تُصدَّر بـ
 * `art_pipeline.py export-bg <name>` من `art/library/bg`. اسم غير معروف = لا خلفية صورة (تدرّج احتياطي).
 */
object SceneBackgrounds {
    val byName: Map<String, Int> = mapOf(
        "bg_home_cozy" to R.drawable.scene_bg_home_cozy,
        "bg_market_day" to R.drawable.scene_bg_market_day,
        "bg_mirror_hall" to R.drawable.scene_bg_mirror_hall,
    )

    @DrawableRes fun resFor(name: String?): Int? = name?.let { byName[it] }
}
