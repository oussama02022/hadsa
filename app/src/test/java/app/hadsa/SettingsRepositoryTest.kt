package app.hadsa

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import app.hadsa.data.SettingsRepository
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SettingsRepositoryTest {
    @get:Rule val tmp = TemporaryFolder()
    private lateinit var scope: CoroutineScope
    private lateinit var repo: SettingsRepository

    @Before fun setUp() {
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val store = PreferenceDataStoreFactory.create(scope = scope) { File(tmp.root, "settings.preferences_pb") }
        repo = SettingsRepository(store)
    }

    @After fun tearDown() = scope.cancel()

    @Test fun vibrationIsOnByDefault() = runBlocking {
        assertTrue(repo.vibrationEnabled.first())
    }

    @Test fun reduceMotionIsOffByDefaultAndStored() = runBlocking {
        assertFalse(repo.reduceMotion.first())
        repo.setReduceMotion(true)
        assertTrue(repo.reduceMotion.first())
    }

    @Test fun turningOffIsStored() = runBlocking {
        repo.setVibrationEnabled(false)
        assertFalse(repo.vibrationEnabled.first())
    }

    @Test fun canTurnBackOn() = runBlocking {
        repo.setVibrationEnabled(false)
        repo.setVibrationEnabled(true)
        assertTrue(repo.vibrationEnabled.first())
    }
}
