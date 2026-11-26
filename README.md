# POS Order Agent

这是一个用于学习 Spring AI Tool Calling 的第一阶段项目。它只实现订单查询，不包含 RAG、MCP、Memory、多 Agent 或写操作。

## 技术版本

- Java 21
- Spring Boot 3.5.3
- Spring AI 1.1.2
- Spring AI OpenAI ChatModel（连接 DeepSeek 的 OpenAI 兼容接口）
- DeepSeek `deepseek-flash`（支持 Tool Calling）

## 运行

先配置 DeepSeek API Key：

```powershell
$env:JAVA_HOME = "C:\path\to\jdk-21"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
$env:DEEPSEEK_API_KEY = "替换为 DeepSeek API Key"
.\mvnw.cmd spring-boot:run
```

先用 `java -version` 确认当前进程实际使用 Java 21。仅在 `pom.xml` 中声明 Java 21，并不能修正机器上指向 Java 8 的 `JAVA_HOME`。

调用接口：

```powershell
Invoke-RestMethod -Method Post `
  -Uri http://localhost:8080/api/agent/chat `
  -ContentType application/json `
  -Body '{"conversationId":"chat-001","message":"帮我查询订单80002为什么失败"}'
```

响应格式：

```json
{
  "answer": "订单 80002 状态为 FAILED，失败原因为下游服务调用超时。"
}
```

同一个 `conversationId` 的后续请求会携带窗口内的历史消息。服务端会把商户 ID 与客户端传入的 `conversationId` 组合成真实 Memory Key，避免商户之间共享会话。当前为学习用内存存储，应用重启后历史会丢失。

每次调用模型前，控制台会打印该会话已保存的历史消息和当前用户消息。这些日志可能包含对话内容，生产环境应关闭或脱敏。

## 模拟数据与租户隔离

本地开发默认商户是 `10001`，配置位于 `application.yml`。`80001` 和 `80002` 属于该商户；`80003` 属于商户 `20002`，查询时会得到与不存在订单相同的结果，避免泄露跨商户数据。

`FixedTenantContext` 仅在非 `prod` Profile 生效。生产环境必须实现 `TenantContext`，从经过认证的可信上下文读取商户身份，不能接受模型生成或用户传入的商户 ID 作为授权依据。

## Tool Calling 链路

1. `AgentController` 接收自然语言并调用 `OrderAgentService`。
2. `ChatClient` 把系统提示、用户消息以及由 `@Tool` 生成的工具名称、描述和 JSON Schema 发给模型。
3. 模型只生成调用 `queryOrder` 的请求及 `orderId` 参数；模型本身不会执行 Java 方法。
4. Spring AI 根据工具名分派到 `OrderTools.queryOrder`。
5. 工具从服务端 `TenantContext` 获取商户 ID，再调用 `OrderService` 按商户和订单联合查询。
6. Spring AI 将结构化工具结果序列化并追加到模型上下文，再次请求模型。
7. 模型依据工具结果组织最终中文答案；`ChatClient` 将答案返回给 Controller。

权限边界在 Java 代码中，而不是 Prompt 中。Prompt 只是帮助模型正确选工具，不能作为访问控制。

## 测试

```powershell
.\mvnw.cmd test
```

单元测试覆盖正常查询、失败原因、未知订单、跨商户隔离以及 HTTP 参数校验。真实模型是否会选中工具属于非确定性集成行为，需要配置有效 API Key 后通过上述接口验证。

需要观察模型第一次返回的 Tool Call、但不执行工具时，可以在非 `prod` Profile 调用学习接口：

```powershell
$body = @{
  conversationId = "debug-chat-001"
  message = "帮我查询订单80002为什么失败"
} | ConvertTo-Json
Invoke-RestMethod -Method Post `
  -Uri http://localhost:8080/api/agent/debug/tool-decision `
  -ContentType application/json `
  -Body $body
```

该接口设置了 `internalToolExecutionEnabled(false)`，返回 `requiresToolExecution`、`answer` 和 `toolCalls`。其中 `toolCalls[].arguments` 是 JSON 对象而不是转义字符串。它不会执行 `queryOrder`，并且在 `prod` Profile 下不会注册。

调试接口也会按 `conversationId` 读写 Chat Memory，但使用独立的 `merchantId:tool-decision:conversationId` 命名空间，不会污染正式聊天会话。由于它不执行工具，存入历史的是“建议调用哪个工具，但未执行”的文本摘要，避免保存没有对应 Tool Response 的未完成 Tool Call。

`conversationId` 可以省略或传空白值。服务端会生成 UUID，并在响应的 `conversationId` 字段中返回；后续请求需要传回该 ID 才能继续同一会话。
