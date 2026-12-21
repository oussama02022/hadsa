package app.hadsa.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import app.hadsa.domain.calcInSampleSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * T-112: يفك ترميز صور المراحل خارج الخيط الرئيسي بعد حساب `inSampleSize` من عرض اللوحة،
 * ويحتفظ بآخر الصور في ذاكرة مؤقتة (ثُمن الذاكرة المتاحة للتطبيق).
 */
class ImageLoader(private val context: Context) {

    private val cache = object : LruCache<String, Bitmap>(cacheKb()) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    suspend fun load(asset: String, reqWidth: Int, reqHeight: Int): Bitmap? {
        val key = "$asset@${reqWidth}x$reqHeight"
        cache.get(key)?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.assets.open(asset).use { BitmapFactory.decodeStream(it, null, bounds) }
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = calcInSampleSize(bounds.outWidth, bounds.outHeight, reqWidth, reqHeight)
                }
                context.assets.open(asset).use { BitmapFactory.decodeStream(it, null, opts) }
            }.getOrNull()?.also { cache.put(key, it) }
        }
    }

    private companion object {
        fun cacheKb(): Int = (Runtime.getRuntime().maxMemory() / 1024 / 8).toInt().coerceAtLeast(1024)
    }
}
