package me.rerere.rikkahub.plus

import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import org.junit.Assert.*
import org.junit.Test

class PluginHostTest {
    private val sample = """{"api":1,"id":"local.a","version":1,"name":"测试","chat":"CHAT","dream":"DREAM"}"""
    private val p = PluginHost.parse(sample)
    private val installed = PluginHost.install(PluginState(), p)
    private val active = PluginHost.toggle(installed, p.id, true)
    private fun chat(s: PluginState) = PluginHost.instructions(Hook.CHAT, listOf(s))

    @Test fun silentByDefault() {
        assertEquals("", chat(PluginState()))
        assertEquals("", chat(installed))
        assertEquals("", chat(PluginHost.toggle(active, p.id, false)))
        assertEquals(PluginState(), PluginHost.remove(active, p.id))
    }

    @Test fun stagesAreSeparate() {
        assertEquals("[Plugin local.a v1]\nCHAT", chat(active))
        assertEquals("[Plugin local.a v1]\nDREAM", PluginHost.instructions(Hook.DREAM, listOf(active)))
    }

    @Test fun upgradesRequireOptIn() {
        assertTrue(runCatching { PluginHost.install(active, p) }.isFailure)
        assertEquals("", chat(PluginHost.install(active, p.copy(version = 2))))
    }

    @Test fun sharedMemoryRequiresAgreement() {
        for (other in listOf(installed, PluginState(), active.copy(installed = listOf(p.copy(dream = "OTHER"))))) {
            assertEquals("", PluginHost.instructions(Hook.DREAM, listOf(active, other)))
        }
        assertTrue(PluginHost.instructions(Hook.DREAM, listOf(active, active)).endsWith("DREAM"))
        assertEquals("", PluginHost.instructions(Hook.DREAM, emptyList()))
    }

    @Test fun malformedInputIsRejected() {
        listOf("{}", sample.replace("local.a", "plus.fake"), sample.replace(":1", ":2"),
            sample.replace("CHAT", "x".repeat(2001)), sample.replace("chat", "script"),
            sample.replace("local.a", "../file"), "x".repeat(12001)
        ).forEach { assertTrue(runCatching { PluginHost.parse(it) }.isFailure) }
    }

    @Test fun stableOrderingAndLimit() {
        var s = active
        for (i in 1..7) {
            val next = p.copy(id = "local.$i")
            s = PluginHost.toggle(PluginHost.install(s, next), next.id, true)
        }
        assertEquals(chat(s), chat(s.copy(installed = s.installed.reversed())))
        assertTrue(runCatching { PluginHost.install(s, PluginHost.continuity) }.isFailure)
    }

    @Test fun persistence() {
        assertEquals(active, Json.decodeFromString<PluginState>(Json.encodeToString(active)))
        assertEquals(PluginState(), Json.decodeFromString<PluginState>("{}"))
        assertEquals(PluginHost.continuity, PluginHost.parse(Json.encodeToString(PluginHost.continuity)))
    }
}
