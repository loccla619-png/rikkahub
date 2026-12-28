package me.rerere.rikkahub.plus

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import me.rerere.rikkahub.ui.components.ui.CardGroup
import me.rerere.rikkahub.ui.components.ui.switchItem

@Composable
internal fun PluginSettings(state: PluginState, memory: Boolean, update: (PluginState) -> Unit) {
    var draft by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<PromptPlugin?>(null) }
    var removing by remember { mutableStateOf(false) }
    Text("私人插件 · ${state.enabled.size} 已启用", style = MaterialTheme.typography.titleMedium)
    Text(
        "仅影响此助手。聊天规则也随上下文压缩发送。做梦规则仅在开启记忆后生效，共享记忆只采用各助手一致启用的规则。",
        style = MaterialTheme.typography.bodySmall,
    )
    CardGroup {
        if (state.installed.none { it.id == PluginHost.continuity.id }) {
            item(onClick = { selected = PluginHost.continuity }) {
                Text("查看内置插件 · 往事与称呼")
            }
        }
        item(onClick = { draft = "" }) { Text("粘贴 JSON 安装或升级") }
        state.installed.forEach { p ->
            switchItem(
                checked = p.id in state.enabled,
                onCheckedChange = { update(PluginHost.toggle(state, p.id, it)) },
                headlineContent = { Text(p.name) },
                supportingContent = {
                    Text(listOfNotNull(
                        "v${p.version}",
                        "聊天".takeIf { p.chat.isNotBlank() },
                        (if (memory) "做梦" else "做梦（记忆关闭）").takeIf { p.dream.isNotBlank() },
                    ).joinToString(" · "))
                },
            )
            item(onClick = { selected = p }) { Text("查看规则与卸载 · ${p.id}") }
        }
    }
    draft?.let { value ->
        val parsed = remember(value) {
            try {
                Result.success(PluginHost.parse(value).also { PluginHost.install(state, it) })
            } catch (e: IllegalArgumentException) {
                Result.failure<PromptPlugin>(e)
            }
        }
        AlertDialog(
            onDismissRequest = { draft = null },
            title = { Text("导入规则插件") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(
                        value = value,
                        onValueChange = { draft = it.take(PluginHost.MAX_JSON + 1) },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 8,
                        placeholder = { Text("""{"api":1,"id":"my.test","version":1,"name":"示例","chat":"简明回答"}""") },
                    )
                    if (value.isNotEmpty()) parsed.exceptionOrNull()?.let { Text(it.message.orEmpty()) }
                }
            },
            confirmButton = {
                TextButton(enabled = parsed.isSuccess, onClick = {
                    selected = parsed.getOrNull()
                    draft = null
                }) { Text("预览") }
            },
            dismissButton = { TextButton(onClick = { draft = null }) { Text("取消") } },
        )
    }
    selected?.let { p ->
        val existing = state.installed.find { it.id == p.id }
        val installed = existing == p
        val close = { selected = null; removing = false }
        AlertDialog(
            onDismissRequest = close,
            title = { Text(if (removing) "确认卸载？" else p.name) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text("${p.id} · v${p.version}")
                    if (p.chat.isNotBlank()) Text("\n聊天与压缩\n${p.chat}")
                    if (p.dream.isNotBlank()) Text("\n后台整理与手动做梦\n${p.dream}")
                    Text("\n启用后规则会发送给模型，可能影响工具调用。只使用可信内容。安装或升级后默认关闭。")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (installed && !removing) {
                        removing = true
                    } else {
                        if (installed) update(PluginHost.remove(state, p.id))
                        else update(PluginHost.install(state, p))
                        close()
                    }
                }, enabled = existing != null || state.installed.size < PluginHost.MAX_COUNT) {
                    Text(when {
                        installed -> "卸载"
                        existing != null -> "升级并关闭"
                        state.installed.size >= PluginHost.MAX_COUNT -> "已达上限"
                        else -> "安装"
                    })
                }
            },
            dismissButton = { TextButton(onClick = close) { Text("返回") } },
        )
    }
}
