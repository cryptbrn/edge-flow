package id.my.cryptbrn.edgeflow.data

import androidx.datastore.core.CorruptionException
import id.my.cryptbrn.edgeflow.domain.model.Action
import id.my.cryptbrn.edgeflow.domain.model.ActionSpec
import id.my.cryptbrn.edgeflow.domain.model.AnimationStyle
import id.my.cryptbrn.edgeflow.domain.model.AppConfig
import id.my.cryptbrn.edgeflow.domain.model.AppSettings
import id.my.cryptbrn.edgeflow.domain.model.Defaults
import id.my.cryptbrn.edgeflow.domain.model.Edge
import id.my.cryptbrn.edgeflow.domain.model.Segment
import id.my.cryptbrn.edgeflow.domain.model.TriggerConfig
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.fail
import org.junit.Test

class ConfigSerializerTest {
    @Test
    fun whatIsWrittenReadsBackTheSame() {
        val config = AppConfig(
            settings = AppSettings(
                enabled = false,
                animation = AnimationStyle.Bubble,
                primaryColor = 0xFF123456.toInt(),
                scale = 120,
                listedApps = setOf("id.bank.app"),
            ),
            triggers = mapOf(
                Edge.Bottom to TriggerConfig(
                    edge = Edge.Bottom,
                    size = 80,
                    segments = listOf(
                        Segment(ActionSpec(Action.Home), ActionSpec(Action.OpenApp, "id.bank.app")),
                    ),
                ),
            ),
        )
        assertEquals(config, roundTrip(config))
    }

    @Test
    fun theDefaultsReadBackTheSame() {
        assertEquals(AppConfig(), roundTrip(AppConfig()))
    }

    @Test
    fun anEmptyDocumentIsAFreshInstall() {
        assertEquals(AppConfig(), read("{}"))
    }

    @Test
    fun whatAnOlderVersionLeftOutGetsItsDefault() {
        val config = read("""{"settings":{"enabled":false,"scale":70}}""")
        assertFalse(config.settings.enabled)
        assertEquals(70, config.settings.scale)
        assertEquals(AppSettings().holdDurationMs, config.settings.holdDurationMs)
        assertEquals(Defaults.triggers, config.triggers)
    }

    @Test
    fun whatIsNoLongerKnownIsIgnoredOrDropped() {
        val config = read(
            """{
                "settings": {"removedLater": true, "vibration": "Shake"},
                "triggers": {
                    "Bottom": {
                        "edge": "Bottom", "size": 90,
                        "segments": [{
                            "quick": {"action": "Teleport"},
                            "hold": {"action": "OpenApp", "data": "id.bank.app"}
                        }]
                    }
                }
            }""",
        )
        assertEquals(AppSettings().vibration, config.settings.vibration)
        val bottom = config.trigger(Edge.Bottom)
        assertEquals(90, bottom.size)
        assertEquals(ActionSpec(Action.None), bottom.segments[0].quick)
        assertEquals(ActionSpec(Action.OpenApp, "id.bank.app"), bottom.segments[0].hold)
    }

    @Test
    fun anEdgeThatWasNeverStoredStartsFromTheDefaults() {
        val config = read("""{"triggers":{}}""")
        assertEquals(Defaults.trigger(Edge.Left), config.trigger(Edge.Left))
    }

    @Test
    fun aDocumentThatCannotBeReadIsReportedAsCorrupt() {
        try {
            read("""{"settings": {"scale": "big"}""")
            fail("A broken document must not read as settings")
        } catch (e: CorruptionException) {
        }
    }

    private fun roundTrip(config: AppConfig): AppConfig {
        return runBlocking {
            val bytes = ByteArrayOutputStream()
            ConfigSerializer.writeTo(config, bytes)
            ConfigSerializer.readFrom(ByteArrayInputStream(bytes.toByteArray()))
        }
    }

    private fun read(document: String): AppConfig {
        return runBlocking {
            ConfigSerializer.readFrom(ByteArrayInputStream(document.toByteArray()))
        }
    }
}
