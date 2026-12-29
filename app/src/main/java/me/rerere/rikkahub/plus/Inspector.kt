package me.rerere.rikkahub.plus

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal data class Section(val title: String, val content: String, val size: Int)
internal class TraceBuilder {
    private var left = 120000
    private val entries = mutableListOf<Section>()
    fun add(title: String, body: String) {
        val shown = body.take(minOf(left, 24000))
        left -= shown.length
        entries.add(Section(title, shown, body.length))
    }
    fun build() = entries.toList()
}

internal data class Inspection(
    val owner: String,
    val sections: List<Section>? = null,
    val model: String = "",
    val time: Long = 0,
)

internal class Recorder {
    private val current = MutableStateFlow<Inspection?>(null)
    val state = current.asStateFlow()

    @Synchronized fun arm(id: String) { current.value = Inspection(id) }
    @Synchronized fun clear(id: String) {
        if (current.value?.owner == id) current.value = null
    }
    @Synchronized fun record(id: String, model: String, collect: TraceBuilder.() -> Unit) {
        val pending = current.value ?: return
        if (pending.owner != id || pending.sections != null) return
        val sections = TraceBuilder().apply(collect).build()
        current.value = Inspection(id, sections, model, System.currentTimeMillis())
    }
}
internal val inspector = Recorder()
