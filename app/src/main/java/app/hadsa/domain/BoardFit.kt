package app.hadsa.domain

/** مقاسات اللوحة بوحدة واحدة (dp في الواجهة). */
data class BoardSize(val width: Float, val height: Float)

/**
 * أكبر مستطيل بنسبة [aspect] (= العرض ÷ الارتفاع، كما في `imageAspectRatio`) يتسع داخل
 * المساحة المتاحة. يُرجع مقاساً صفرياً إن كانت المساحة أو النسبة غير صالحة.
 *
 * يُستعمل في T-118 لعرض اللوحة كاملة بلا تمرير مهما كانت نسبة الصورة (3:4 أو 4:3 أو 1:1).
 */
fun fitBoard(availableWidth: Float, availableHeight: Float, aspect: Double): BoardSize {
    if (availableWidth <= 0f || availableHeight <= 0f || aspect <= 0.0 || !aspect.isFinite()) {
        return BoardSize(0f, 0f)
    }
    val a = aspect.toFloat()
    val heightAtFullWidth = availableWidth / a
    return if (heightAtFullWidth <= availableHeight) {
        BoardSize(availableWidth, heightAtFullWidth)
    } else {
        BoardSize(availableHeight * a, availableHeight)
    }
}
