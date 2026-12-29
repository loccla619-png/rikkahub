package me.rerere.rikkahub.plus

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.text.DateFormat
import java.util.Date

@Composable
internal fun InspectorPanel(id: String) {
    val current by inspector.state.collectAsState()
    val trace = current?.takeIf { it.owner == id }
    var open by remember(id) { mutableStateOf(false) }
    val rows = trace?.sections
    Text("提示词透视", style = MaterialTheme.typography.titleMedium)
    Text(when {
        trace != null && rows != null -> "已记录 · ${trace.model} · ${DateFormat.getTimeInstance().format(Date(trace.time))}"
        trace != null -> "等待此助手的下一次聊天请求。请回到聊天页发一条消息，再回来查看。"
        else -> "只记录下一次聊天请求。含对话和记忆原文，仅在内存保留一份，重新记录会覆盖。请勿分享敏感内容。"
    }, style = MaterialTheme.typography.bodyMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (rows != null) FilledTonalButton(onClick = { open = true }) { Text("查看") }
        if (trace == null || rows != null) TextButton(onClick = { inspector.arm(id) }) {
            Text(if (rows == null) "记录下一次" else "重新记录")
        }
        if (trace != null) TextButton(onClick = { inspector.clear(id) }) {
            Text(if (rows == null) "取消" else "清除")
        }
    }
    if (open && rows != null) Dialog(
        onDismissRequest = { open = false },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.safeDrawingPadding().padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("提示词透视", style = MaterialTheme.typography.headlineSmall)
                    TextButton(onClick = { open = false }) { Text("返回") }
                }
                Text("客户端组装完成时的文本。来源片段与正文有重叠。计数为 UTF-16 长度，不代表 Token 或计费。省略附件、推理、工具参数及结果。", style = MaterialTheme.typography.bodySmall)
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(rows) { index, row ->
                        var expanded by remember(index) { mutableStateOf(false) }
                        FilledTonalButton(
                            onClick = { expanded = !expanded },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("${row.title} · ${row.size}  ${if (expanded) "收起" else "展开"}") }
                        if (expanded) {
                            SelectionContainer { Text(row.content, style = MaterialTheme.typography.bodyMedium) }
                            if (row.content.length < row.size) Text("预览已截断，实际请求不受影响。")
                        }
                    }
                }
            }
        }
    }
}
