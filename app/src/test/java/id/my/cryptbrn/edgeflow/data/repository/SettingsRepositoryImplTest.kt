package id.my.cryptbrn.edgeflow.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import id.my.cryptbrn.edgeflow.data.ConfigSerializer
import id.my.cryptbrn.edgeflow.domain.model.Action
import id.my.cryptbrn.edgeflow.domain.model.ActionSpec
import id.my.cryptbrn.edgeflow.domain.model.AppConfig
import id.my.cryptbrn.edgeflow.domain.model.AppSettings
import id.my.cryptbrn.edgeflow.domain.model.Defaults
import id.my.cryptbrn.edgeflow.domain.model.Edge
import id.my.cryptbrn.edgeflow.domain.model.Slot
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SettingsRepositoryImplTest {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private lateinit var store: DataStore<AppConfig>
    private lateinit var repository: SettingsRepositoryImpl

    @Before
    fun setUp() {
        val folder = Files.createTempDirectory("edgeflow").toFile()
        store = DataStoreFactory.create(
            scope = scope,
            serializer = ConfigSerializer,
            produceFile = {
                File(folder, "config.json")
            },
        )
        repository = SettingsRepositoryImpl(store)
    }

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun aFreshInstallStartsWithTheDefaults() {
        assertEquals(AppConfig(), stored())
    }

    @Test
    fun aTriggerChangesWhileTheOthersStay() {
        runBlocking {
            repository.updateTrigger(Edge.Bottom) { trigger ->
                trigger.copy(size = 70)
            }
        }
        assertEquals(70, stored().trigger(Edge.Bottom).size)
        assertEquals(Defaults.trigger(Edge.Left), stored().trigger(Edge.Left))
    }

    @Test
    fun anEdgeThatWasNeverStoredStartsFromTheDefaultsWhenChanged() {
        runBlocking {
            store.updateData { config ->
                config.copy(triggers = emptyMap())
            }
            repository.updateTrigger(Edge.Top) { trigger ->
                trigger.copy(enabled = true)
            }
        }
        assertEquals(Defaults.trigger(Edge.Top).copy(enabled = true), stored().trigger(Edge.Top))
    }

    @Test
    fun changesThatComeTogetherAreAllKept() {
        runBlocking {
            val changes = (1..CHANGES).map { number ->
                async {
                    repository.updateSettings { settings ->
                        settings.copy(scale = settings.scale + number)
                    }
                }
            }
            changes.awaitAll()
        }
        val expected = AppSettings.DEFAULT_SCALE + (1..CHANGES).sum()
        assertEquals(expected, stored().settings.scale)
    }

    @Test
    fun anActionGoesIntoItsSlotAndNowhereElse() {
        runBlocking {
            repository.setAction(
                Edge.Bottom,
                zone = 1,
                slot = Slot.Hold,
                spec = ActionSpec(Action.Recents),
            )
        }
        val bottom = stored().trigger(Edge.Bottom)
        assertEquals(ActionSpec(Action.Home), bottom.segments[1].quick)
        assertEquals(ActionSpec(Action.Recents), bottom.segments[1].hold)
        assertEquals(Defaults.trigger(Edge.Bottom).segments[0], bottom.segments[0])
    }

    @Test
    fun anActionForAZoneThatDoesNotExistIsLeftAlone() {
        runBlocking {
            repository.setAction(
                Edge.Bottom,
                zone = 7,
                slot = Slot.Quick,
                spec = ActionSpec(Action.Recents),
            )
        }
        assertEquals(Defaults.trigger(Edge.Bottom), stored().trigger(Edge.Bottom))
    }

    @Test
    fun togglingTheGesturesReportsTheStateItLeftThemIn() {
        assertFalse(toggle())
        assertFalse(stored().settings.enabled)
        assertTrue(toggle())
        assertTrue(stored().settings.enabled)
    }

    @Test
    fun aBackupHoldsEverythingAndPutsItAllBack() {
        runBlocking {
            repository.updateTrigger(Edge.Bottom) { trigger ->
                trigger.copy(size = 70)
            }
            repository.updateSettings { settings ->
                settings.copy(scale = 111, listedApps = setOf("id.bank.app"))
            }
        }
        val backup = export()
        assertTrue(backup.contains("111"))
        runBlocking {
            repository.updateSettings { settings ->
                AppSettings()
            }
        }
        assertTrue(restore(backup))
        assertEquals(111, stored().settings.scale)
        assertEquals(setOf("id.bank.app"), stored().settings.listedApps)
        assertEquals(70, stored().trigger(Edge.Bottom).size)
    }

    @Test
    fun textThatIsNotABackupChangesNothingAndSaysSo() {
        val before = stored()
        assertFalse(restore("hello"))
        assertFalse(restore("{\"settings\": {\"scale\": \"big\"}}"))
        assertEquals(before, stored())
    }

    @Test
    fun aBackupWithLessInItKeepsWhatItHasAndDefaultsTheRest() {
        assertTrue(restore("{\"settings\": {\"enabled\": false}}"))
        assertFalse(stored().settings.enabled)
        assertEquals(Defaults.triggers, stored().triggers)
    }

    private fun export(): String {
        return runBlocking {
            repository.export()
        }
    }

    private fun restore(document: String): Boolean {
        return runBlocking {
            repository.restore(document)
        }
    }

    private fun toggle(): Boolean {
        return runBlocking {
            repository.toggleGestures()
        }
    }

    private fun stored(): AppConfig {
        return runBlocking {
            repository.config.first()
        }
    }

    private companion object {
        const val CHANGES = 20
    }
}
