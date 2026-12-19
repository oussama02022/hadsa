package app.hadsa.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.hadsa.domain.Progress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.progressDataStore by preferencesDataStore(name = "hadsa_progress")

/** يحفظ التقدم محلياً. كل تغيير يُكتب فوراً وبشكل ذرّي داخل edit. */
class ProgressRepository(context: Context) {
    private val store = context.applicationContext.progressDataStore

    val progress: Flow<Progress> = store.data.map { it.toProgress() }

    suspend fun complete(levelId: String, reward: Int) {
        store.edit { prefs ->
            val current = prefs.toProgress()
            val next = current.complete(levelId, reward)
            if (next !== current) {
                prefs[COMPLETED] = next.completed
                prefs[COINS] = next.coins
            }
        }
    }

    private fun Preferences.toProgress() = Progress(
        completed = this[COMPLETED] ?: emptySet(),
        coins = this[COINS] ?: 0,
    )

    private companion object {
        val COMPLETED = stringSetPreferencesKey("completed_levels")
        val COINS = intPreferencesKey("coins")
    }
}
