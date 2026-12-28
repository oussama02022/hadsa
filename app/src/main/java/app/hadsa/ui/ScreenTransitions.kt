package app.hadsa.ui

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith

/** انتقال موحّد بين الشاشات: تلاشٍ سريع. مع «تقليل الحركة» لا انتقال إطلاقًا. */
fun screenTransition(reduceMotion: Boolean): ContentTransform =
    if (reduceMotion) {
        EnterTransition.None togetherWith ExitTransition.None
    } else {
        fadeIn(tween(200)) togetherWith fadeOut(tween(120))
    }
