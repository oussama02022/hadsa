package app.hadsa.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "hadsa_app_settings")

/** إعدادات اللاعب (T-113). الاهتزاز مفعّل افتراضياً. اللغة تبقى في [app.hadsa.LanguageStore]. */
class SettingsRepository(private val store: DataStore<Preferences>) {
    constructor(context: Context) : this(context.applicationContext.settingsDataStore)

    val vibrationEnabled: Flow<Boolean> = store.data.map { it[VIBRATION] ?: true }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        store.edit { it[VIBRATION] = enabled }
    }

    /** تقليل الحركة (S-2): يعطّل الحركة الدائمة في المشاهد. مُوقَف افتراضياً. */
    val reduceMotion: Flow<Boolean> = store.data.map { it[REDUCE_MOTION] ?: false }

    suspend fun setReduceMotion(enabled: Boolean) {
        store.edit { it[REDUCE_MOTION] = enabled }
    }

    companion object {
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val VIBRATION = booleanPreferencesKey("vibration_enabled")
    }
}
