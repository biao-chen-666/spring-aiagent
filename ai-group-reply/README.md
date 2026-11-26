# AI Chat Buddy

AI 群聊嘴替后端。当前只实现第一阶段：调用 DeepSeek，生成 4 条结构化聊天回复。

## 1. 当前技术架构

```text
HTTP 请求
  -> ReplyController          参数接收与 Bean Validation
  -> ReplyGenerationService   业务规则和模型结果校验
  -> ReplyModelClient         模型调用边界
  -> SpringAiReplyModelClient Spring AI ChatClient
  -> DeepSeek OpenAI 兼容 API
```

关键设计：

- Controller 不直接调用模型。
- Prompt 由 `ReplyPromptService` 集中维护。
- 模型输出先转换为 Java 对象，再校验数量、必填字段、情绪枚举和重复内容。
- `ReplyModelClient` 隔离模型供应商，后续更换模型时不影响 Controller 和业务规则。
- 请求不保存到数据库，符合第一阶段不长期存储聊天内容的范围。

## 2. 版本和 Maven 依赖

| 项目 | 版本/用途 |
|---|---|
| Java | 21 |
| Spring Boot | 3.5.3 |
| Spring AI | 1.1.2 |
| `spring-boot-starter-web` | REST API 和内嵌 Tomcat |
| `spring-boot-starter-validation` | 请求参数校验 |
| `spring-ai-starter-model-openai` | 通过 OpenAI 兼容协议连接 DeepSeek |
| `spring-boot-starter-test` | JUnit、AssertJ、MockMvc 测试 |

Spring AI 1.1.x 支持 Spring Boot 3.4.x 和 3.5.x。本项目通过 Spring AI BOM 统一管理 Spring AI 模块版本，不在单个依赖上重复指定版本。

## 3. 目录结构

当前阶段已经创建的目录：

```text
ai-group-reply/
├─ pom.xml
├─ README.md
└─ src/
   ├─ main/
   │  ├─ java/com/menusifu/chatbuddy/
   │  │  ├─ ChatBuddyApplication.java
   │  │  ├─ reply/
   │  │  │  ├─ ReplyGenerationService.java
   │  │  │  ├─ ReplyPromptService.java
   │  │  │  ├─ ReplyModelClient.java
   │  │  │  ├─ SpringAiReplyModelClient.java
   │  │  │  ├─ InvalidModelResponseException.java
   │  │  │  ├─ ReplyModelException.java
   │  │  │  └─ model/
   │  │  │     ├─ ReplyGeneration.java
   │  │  │     └─ ReplyOption.java
   │  │  └─ web/
   │  │     ├─ ReplyController.java
   │  │     ├─ GlobalExceptionHandler.java
   │  │     ├─ ApiError.java
   │  │     └─ dto/ReplyRequest.java
   │  └─ resources/application.yml
   └─ test/java/com/menusifu/chatbuddy/
      ├─ ChatBuddyApplicationTests.java
      ├─ reply/ReplyGenerationServiceTest.java
      └─ web/ReplyControllerTest.java
```

后续 MVP 的规划目录（本阶段不创建、不实现）：

```text
src/main/java/com/menusifu/chatbuddy/
├─ sticker/       # 模板选择和 StickerService
├─ image/         # SVG/Canvas 合成和 PNG 导出
└─ common/        # 真正出现跨模块公共能力后再建立
```

前端 Vue 3 后续放在独立的 `ai-group-reply-web/`，避免和 Maven 后端源码混放。

## 4. 配置 DeepSeek

PowerShell 当前窗口设置环境变量：

```powershell
$env:DEEPSEEK_API_KEY='你的 DeepSeek Key'
```

可选配置：

```powershell
$env:DEEPSEEK_BASE_URL='https://api.deepseek.com'
$env:DEEPSEEK_MODEL='deepseek-flash'
$env:GROUP_REPLY_PORT='8090'
```

Key 不写入 `application.yml`，也不提交到代码仓库。

## 5. 启动项目

在 `ai-group-reply` 项目目录运行：

```powershell
$env:JAVA_HOME='C:\Users\zsnq\.jdks\jbr-21.0.9'
$env:Path="$env:JAVA_HOME\bin;$env:Path"
.\mvnw.cmd spring-boot:run
```

## 6. 调用接口

```powershell
$body = @{
    message      = '老板说：这个需求今天能不能完成？'
    scene        = '工作群'
    relationship = '老板'
    tone         = '搞笑'
    intensity    = 3
} | ConvertTo-Json

Invoke-RestMethod `
    -Method Post `
    -Uri 'http://localhost:8090/api/replies/generate' `
    -ContentType 'application/json; charset=utf-8' `
    -Body $body
```

响应结构：

```json
{
  "replies": [
    {
      "style": "幽默型",
      "text": "工位已就绪，灵魂还在加载",
      "stickerMood": "tired"
    }
  ]
}
```

实际成功响应固定包含 4 个 `replies`。重复调用同一接口就是“重新生成”，第一阶段不额外保存生成记录。

## 7. 运行测试

```powershell
.\mvnw.cmd -o test
```

测试不调用真实模型，不消耗 DeepSeek 额度，覆盖：

- Spring Boot 上下文启动；
- 正常请求返回 4 条结构化回复；
- 请求字段校验返回 HTTP 400；
- 模型少于 4 条回复时拒绝结果；
- 模型返回重复回复时拒绝结果。

当前结果：6 个测试全部通过。

## 8. 第一阶段验收标准

- [x] 项目能够编译和启动。
- [x] `POST /api/replies/generate` 接收方案规定的 5 个字段。
- [x] 一次模型调用生成 4 条回复。
- [x] 返回 `ReplyGeneration`/`ReplyOption` 结构化 Java 对象。
- [x] 输入和模型输出都有校验。
- [x] 自动化测试不依赖真实模型。
- [ ] 使用你自己的 DeepSeek Key 完成一次真实接口调用并人工评价回复质量。

完成最后一项人工验收后，再进入前端或表情包阶段。
