package me.rerere.rikkahub.plus

import org.junit.Test
import org.junit.Assert.*

class InspectorTest {
    @Test fun scopeAndLifetime() {
        val r = Recorder()
        r.record("a", "m") { error("disabled") }
        r.arm("a")
        r.record("b", "m") { error("wrong assistant") }
        r.record("a", "m") { add("first", "hello") }
        r.record("a", "m") { error("already recorded") }
        r.clear("b")
        assertEquals("hello", r.state.value?.sections?.single()?.content)
        r.arm("a")
        assertNull(r.state.value?.sections)
        r.clear("a")
        assertNull(r.state.value)
    }

    @Test fun boundedPreview() {
        val b = TraceBuilder()
        repeat(7) { b.add("body", "a".repeat(30000)) }
        assertEquals(120000, b.build().sumOf { it.content.length })
        assertEquals(30000, b.build().last().size)
    }
}
