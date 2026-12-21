package app.hadsa.domain

/**
 * أكبر قوة للعدد 2 تُقسَم بها الصورة دون أن ينزل أي بُعد عن المقاس المطلوب (T-112).
 * نفس منطق `BitmapFactory.Options.inSampleSize`. مدخلات غير موجبة تعطي 1.
 */
fun calcInSampleSize(srcWidth: Int, srcHeight: Int, reqWidth: Int, reqHeight: Int): Int {
    if (srcWidth <= 0 || srcHeight <= 0 || reqWidth <= 0 || reqHeight <= 0) return 1
    var sample = 1
    while (srcWidth / (sample * 2) >= reqWidth && srcHeight / (sample * 2) >= reqHeight) {
        sample *= 2
    }
    return sample
}
