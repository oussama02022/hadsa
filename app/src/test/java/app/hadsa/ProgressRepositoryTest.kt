package app.hadsa

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import app.hadsa.data.ProgressRepository
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** T-105: يثبت أن التقدم يُكتب إلى الملف ويعود نفسه بعد «إعادة التشغيل» (مستودع جديد على الملف ذاته). */
class ProgressRepositoryTest {
    @get:Rule val tmp = TemporaryFolder()
    private lateinit var scope: CoroutineScope
    private lateinit var file: File

    private fun openStore(): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(scope = scope) { file }

    @Before fun setUp() {
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        file = File(tmp.root, "progress.preferences_pb")
    }

    @After fun tearDown() = scope.cancel()

    @Test fun startsEmpty() = runBlocking {
        val p = ProgressRepository(openStore()).progress.first()
        assertTrue(p.completed.isEmpty())
        assertEquals(0, p.coins)
    }

    @Test fun completionIsStored() = runBlocking {
        val repo = ProgressRepository(openStore())
        repo.complete("p01_l001", 5)
        val p = repo.progress.first()
        assertTrue(p.isCompleted("p01_l001"))
        assertEquals(5, p.coins)
    }

    @Test fun completingTwiceDoesNotPayTwice() = runBlocking {
        val repo = ProgressRepository(openStore())
        repo.complete("p01_l001", 5)
        repo.complete("p01_l001", 5)
        assertEquals(5, repo.progress.first().coins)
    }

    @Test fun accumulatesAcrossLevels() = runBlocking {
        val repo = ProgressRepository(openStore())
        repo.complete("p01_l001", 5)
        repo.complete("p01_l002", 7)
        val p = repo.progress.first()
        assertEquals(setOf("p01_l001", "p01_l002"), p.completed)
        assertEquals(12, p.coins)
    }

    @Test fun survivesRecreatingTheStoreOnTheSameFile() = runBlocking {
        // مستودع أول يكتب ثم يُغلق نطاقه، ثم مستودع ثانٍ يقرأ الملف نفسه (كإعادة تشغيل التطبيق).
        val firstScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val first = ProgressRepository(PreferenceDataStoreFactory.create(scope = firstScope) { file })
        first.complete("p01_l001", 5)
        first.complete("p01_l002", 7)
        firstScope.coroutineContext[Job]!!.cancelAndJoin() // ينتظر تحرير الملف قبل فتح المستودع الثاني

        val reopened = ProgressRepository(openStore()).progress.first()
        assertEquals(setOf("p01_l001", "p01_l002"), reopened.completed)
        assertEquals(12, reopened.coins)
        assertFalse(reopened.isCompleted("p01_l003"))
    }

    @Test fun rewardIsNotRepaidAfterRestart() = runBlocking {
        val firstScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        ProgressRepository(PreferenceDataStoreFactory.create(scope = firstScope) { file }).complete("p01_l001", 5)
        firstScope.coroutineContext[Job]!!.cancelAndJoin() // ينتظر تحرير الملف قبل فتح المستودع الثاني

        val repo = ProgressRepository(openStore())
        repo.complete("p01_l001", 5)
        assertEquals(5, repo.progress.first().coins)
    }
}
