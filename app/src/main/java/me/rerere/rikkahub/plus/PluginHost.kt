package me.rerere.rikkahub.plus

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Declarative instructions only. No app context, callback, URL or executable code. */
@Serializable
data class PromptPlugin(
    val api: Int,
    val id: String,
    val version: Int,
    val name: String,
    val chat: String = "",
    val dream: String = "",
)

@Serializable
data class PluginState(
    val installed: List<PromptPlugin> = emptyList(),
    val enabled: Set<String> = emptySet(),
)

enum class Hook { CHAT, DREAM }

object PluginHost {
    const val MAX_COUNT = 8
    const val MAX_JSON = 12000
    private val idPattern = Regex("[a-z][a-z0-9.-]{1,47}")
    val continuity = PromptPlugin(
        api = 1,
        id = "plus.continuity",
        version = 1,
        name = "往事与称呼",
        chat = "谈及往事时，区分有记录的事实和无法确认的细节。没有记录时直接说明，不编造共同经历。沿用用户明确指定的称呼。",
        dream = "整理时保留用户明确表达的称呼偏好和重要事件的日期。区分计划和已发生的事情，不推断情绪或关系。遵守原有记忆规则。",
    )

    private fun valid(p: PromptPlugin): Boolean =
        p.api == 1 && p.version > 0 && idPattern.matches(p.id) &&
            p.name.isNotBlank() && p.name.length <= 40 && p.name.none { it.isISOControl() } &&
            (p.chat.isNotBlank() || p.dream.isNotBlank()) &&
            p.chat.length + p.dream.length <= 2000 &&
            (p.chat + p.dream).none { it.isISOControl() && it != '\n' && it != '\t' }

    fun parse(text: String): PromptPlugin {
        require(text.length <= MAX_JSON) { "配置过长" }
        val p = try {
            Json.decodeFromString<PromptPlugin>(text)
        } catch (_: IllegalArgumentException) {
            throw IllegalArgumentException("JSON 格式或字段不正确，请查看示例")
        }
        require(valid(p)) { "请检查接口版本、标识和规则，正文共限 2000 字符" }
        require(!p.id.startsWith("plus.") || p == continuity) { "plus. 为内置标识" }
        return p
    }

    fun install(state: PluginState, p: PromptPlugin): PluginState {
        require(valid(p) && (!p.id.startsWith("plus.") || p == continuity))
        val old = state.installed.find { it.id == p.id }
        require(old == null || p.version > old.version) { "已有同名标识，请提高版本号" }
        require(old != null || state.installed.size < MAX_COUNT) { "每个助手最多安装 8 个插件" }
        return remove(state, p.id).let { it.copy(installed = it.installed + p) }
    }

    fun remove(state: PluginState, id: String) = PluginState(
        state.installed.filterNot { it.id == id }, state.enabled - id
    )

    fun toggle(state: PluginState, id: String, on: Boolean): PluginState {
        require(state.installed.any { it.id == id })
        return state.copy(enabled = if (on) state.enabled + id else state.enabled - id)
    }

    private fun active(state: PluginState) = state.installed.take(MAX_COUNT)
        .filter { it.id in state.enabled && valid(it) && (!it.id.startsWith("plus.") || it == continuity) }
        .distinctBy { it.id }

    // Shared memory accepts only exact agreement, including version and content.
    fun instructions(hook: Hook, states: List<PluginState>): String {
        if (states.isEmpty()) return ""
        val common = states.map { active(it).toSet() }.reduce { a, b -> a intersect b }
        return common.sortedBy { it.id }.mapNotNull { p ->
            val body = if (hook == Hook.CHAT) p.chat else p.dream
            if (body.isBlank()) null else "[Plugin ${p.id} v${p.version}]\n$body"
        }.joinToString("\n\n")
    }
}
