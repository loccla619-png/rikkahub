# RikkaHub Plus · 私人插件框架 0.1

基线为 RikkaHub 3.4.1，提交 52656fa1ff48e21381214b8e43e760e5a53d446d。此目录的说明对应源码版，尚未完成 Android 整包验证。

## 试用路径

1. 编译并安装 GitHub Debug 版本后，打开助手 → 记忆 → 设置 → 私人插件。
2. 预览内置的「往事与称呼」，点安装，再打开开关。或者复制 [示例文件](continuity.json) 的全文，点「粘贴 JSON 安装或升级」。
3. 聊天规则随下一轮请求生效。试问「我之前说计划去旅行，能确定我已经去过了吗？」观察模型能否区分计划和事实。模型回复存在随机性。
4. 做梦规则需另行开启原有记忆功能。共享库只接受所有参与该库且启用记忆的助手都启用的完全相同插件。不会自动同步安装。
5. 关闭开关或卸载，可停止后续注入。已经发出的请求和已写入的记忆不会自动撤回。

## 接口 v1

每个助手单独保存配置。api 固定为 1，id 为 2–48 位小写字母、数字、点或连字符，首位字母，plus. 保留。version 为正整数，升级时必须递增。name 最多 40 字符。chat、dream 至少一个非空，总计最多 2000 个 UTF-16 代码单元。每位助手最多安装 8 个。安装和升级默认关闭，按 id 排序，不接受脚本字段。

- CHAT 在模板处理后追加到系统消息。普通聊天和压缩共用请求前缀。
- DREAM 追加到后台整理和手动清理的系统提示词。不会增加工具或直接访问数据库。
- 插件内容是发给模型的文字，能影响模型使用已有工具的决定。检查完整规则后再开启，勿填写密钥。插件配置随助手数据保存，分享助手或备份前检查内容。
- 没有动态代码加载、插件联网或独立后台进程。暂不提供直接拦截记忆写入、替换内置规则或改写回答的接口。

## 开发与验证

核心见 app/src/main/java/me/rerere/rikkahub/plus/PluginHost.kt，界面见同目录 PluginSettings.kt。聊天和记忆整理分别接入 ChatRequestFactory 和 MemoryConsolidator。

具备完整 Android 构建环境后，在仓库根目录运行：

```powershell
.\gradlew.bat :app:testGithubDebugUnitTest --tests me.rerere.rikkahub.plus.PluginHostTest
.\gradlew.bat :app:assembleGithubDebug
```

上游使用 JDK 21 和 Android 37.2 编译平台，检查上游 Google Services 配置要求。不要将个人配置提交到公开仓库。当前沿用上游 Debug 包名后缀 .debug，未改发行版签名。
