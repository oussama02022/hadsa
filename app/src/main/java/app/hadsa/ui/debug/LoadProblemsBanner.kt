package app.hadsa.ui.debug

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hadsa.domain.LoadProblem

/**
 * شريط أحمر لنسخ debug فقط (T-117): يعرض الملفات التي أُسقطت عند التحميل وأسبابها
 * بدل أن تختفي مرحلة بصمت. لا يُستدعى في release (يحميه `BuildConfig.DEBUG` عند الاستدعاء).
 * النص بالإنجليزية والعربية معاً لأنه أداة مطوّر لا واجهة لاعب.
 */
@Composable
fun LoadProblemsBanner(problems: List<LoadProblem>, modifier: Modifier = Modifier) {
    if (problems.isEmpty()) return
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFFB00020))
            .padding(8.dp),
    ) {
        Text(
            "⚠ Level load problems / مشاكل في تحميل المراحل: ${problems.size}",
            color = Color.White,
            fontSize = 13.sp,
        )
        problems.take(3).forEach {
            Text("${it.file}: ${it.reason}", color = Color.White, fontSize = 11.sp, maxLines = 2)
        }
        if (problems.size > 3) Text("+${problems.size - 3} …", color = Color.White, fontSize = 11.sp)
    }
}
