# RuoYi-AI 模块说明

基于官方 [RuoYi-Vue 3.9.3](https://gitee.com/y_project/RuoYi-Vue) 的 AI 二开模块：在保留若依全部原生能力的基础上，新增独立子模块 `ruoyi-ai` 与配套前端页面，提供兼容 OpenAI Chat Completions 协议的智能对话能力。

## 一、功能特性

| 能力 | 说明 |
| --- | --- |
| 多模型兼容 | 基于 JDK 17 `java.net.http.HttpClient` 直连 `/v1/chat/completions`，可对接 OpenAI、DeepSeek、通义千问、智谱、Ollama 等 |
| 流式输出 | SSE 逐字返回（`delta` / `done` / `error` 三类事件），支持前端中途停止生成 |
| 会话持久化 | `ai_conversation` + `ai_message` 保存对话历史，按 `user_id` 隔离，仅本人可见 |
| 上下文记忆 | 自动携带最近 `ruoyi.ai.max-history` 条历史消息构造上下文 |
| 提示词角色 | 内置 5 个角色：通用助手、若依开发助手、代码审查、SQL 优化师、运维排障，可按需扩展 `AiPromptRole` 枚举 |
| 调用审计 | `ai_chat_log` 记录输入、输出、模型、耗时与异常，管理员可在「AI 智能助手 → 调用日志」检索 |
| 安全与限流 | JWT 鉴权、会话归属校验、输入长度限制、单用户滑动窗口限流、前端 Markdown 转义防 XSS、密钥不回传前端 |

## 二、架构

```mermaid
flowchart LR
  UI[ruoyi-ui /ai/chat] -->|SSE + JWT| CTRL[AiChatController]
  CTRL --> SVC[AiChatServiceImpl]
  SVC -->|校验/限流| LIMIT[AiRateLimiter]
  SVC -->|会话与消息| CONV[AiConversationServiceImpl]
  CONV --> DB[(MySQL ai_* 表)]
  SVC -->|OpenAI 协议| CLIENT[OpenAiCompatibleClient]
  CLIENT --> LLM[OpenAI / DeepSeek / Ollama ...]
  SVC -->|调用日志| LOG[AiChatLogMapper]
```

模块依赖：`ruoyi-admin` → `ruoyi-ai` → `ruoyi-common`，不改动若依核心业务模块，可随时通过移除依赖与菜单回滚。

## 三、快速开始

### 1. 初始化数据库

先按若依官方文档执行 `sql/ry_20261117.sql`，再执行：

```bash
mysql -u root -p ruoyi < sql/ai.sql
```

该脚本会创建 3 张表并插入「AI 智能助手」菜单及权限（`ai:chat:list`、`ai:log:list`、`ai:chat:remove`、`ai:log:remove`）。

### 2. 配置模型

编辑 `ruoyi-admin/src/main/resources/application.yml` 的 `ruoyi.ai` 节点，推荐通过环境变量注入密钥：

```bash
# Windows PowerShell
$env:AI_API_KEY = "sk-xxxxxxxx"

# Linux / macOS
export AI_API_KEY=sk-xxxxxxxx
```

以 DeepSeek 为例：

```yaml
ruoyi:
  ai:
    enabled: true
    base-url: https://api.deepseek.com/v1
    api-key: ${AI_API_KEY:}
    model: deepseek-chat
```

以本地 Ollama（无需 API Key）为例：

```yaml
ruoyi:
  ai:
    enabled: true
    base-url: http://localhost:11434/v1
    api-key: ""
    model: qwen2.5:7b
```

### 3. 启动

```bash
# 后端
mvn clean package -DskipTests
java -jar ruoyi-admin/target/ruoyi-admin.jar

# 前端
cd ruoyi-ui
npm install
npm run dev
```

使用 `admin / admin123` 登录后，在左侧菜单「AI 智能助手 → AI 对话」即可体验。

## 四、配置项一览

| 配置项 | 默认值 | 说明 |
| --- | --- | --- |
| `ruoyi.ai.enabled` | `true` | 是否启用 AI 模块 |
| `ruoyi.ai.base-url` | `https://api.openai.com/v1` | OpenAI 兼容 API 基础地址 |
| `ruoyi.ai.api-key` | `${AI_API_KEY:}` | API 密钥，切勿提交到仓库 |
| `ruoyi.ai.model` | `gpt-4o-mini` | 默认模型名称 |
| `ruoyi.ai.system-prompt` | 见配置文件 | 通用角色的系统提示词 |
| `ruoyi.ai.temperature` | `0.7` | 采样温度 |
| `ruoyi.ai.max-tokens` | `2048` | 最大输出 token |
| `ruoyi.ai.max-history` | `20` | 上下文历史消息条数 |
| `ruoyi.ai.max-input-length` | `4000` | 单次输入最大字符数 |
| `ruoyi.ai.connect-timeout` | `10` | 连接超时（秒） |
| `ruoyi.ai.read-timeout` | `120` | 读取超时（秒） |
| `ruoyi.ai.rate-limit-per-minute` | `20` | 单用户每分钟请求上限（0 不限，单节点生效） |

## 五、接口清单

| 方法与路径 | 说明 |
| --- | --- |
| `GET /ai/chat/config` | 获取前端可用配置与角色列表（密钥脱敏） |
| `GET /ai/chat/roles` | 获取内置提示词角色 |
| `GET /ai/chat/conversations` | 当前用户会话列表 |
| `POST /ai/chat/conversations` | 创建会话 |
| `PUT /ai/chat/conversations` | 修改会话标题/角色 |
| `DELETE /ai/chat/conversations/{ids}` | 删除会话（逻辑删除并清理消息） |
| `DELETE /ai/chat/conversations/{conversationId}/messages` | 清空会话消息 |
| `GET /ai/chat/messages/{conversationId}` | 查询会话消息 |
| `POST /ai/chat/completions` | 流式对话（SSE，`text/event-stream`） |
| `POST /ai/chat/completions/sync` | 非流式对话（JSON） |
| `GET /ai/chat/logs` | 调用日志分页（需 `ai:log:list`） |
| `DELETE /ai/chat/logs/{ids}` | 删除调用日志（需 `ai:log:remove`） |

### SSE 事件示例

```text
data: {"type":"delta","content":"你好"}

data: {"type":"done","conversationId":1,"messageId":2,"latencyMs":856}

data: [DONE]
```

异常时返回 `{"type":"error","message":"..."}`；若校验阶段失败（如未配置密钥），直接返回若依标准 `AjaxResult` JSON。

## 六、扩展提示词角色

在 `ruoyi-ai/src/main/java/com/ruoyi/ai/constant/AiPromptRole.java` 中新增枚举项即可，前端会自动从 `/ai/chat/roles` 获取并展示：

```java
TRANSLATOR("translator", "翻译专家", "language", "中英互译与术语润色",
        "你是专业翻译，保持术语一致并给出自然流畅的译文。"),
```

## 七、生产部署建议

1. 密钥通过环境变量或配置中心注入，不要写入 `application.yml` 或提交 Git。
2. 对外暴露时建议在网关层配置 HTTPS 与更严格的限流；多实例部署时用 Redis 替代 `AiRateLimiter` 的内存窗口。
3. `ai_chat_log` 会保存对话内容，请按合规要求配置定期归档与清理，并仅向管理员开放日志权限。
4. 如需知识库问答（RAG），可在 `AiChatServiceImpl#startChat` 中检索业务文档并追加到 `system` 提示词。

## 八、单元测试

```bash
mvn -B test -pl ruoyi-ai -am
```

测试使用 JDK 内置 `HttpServer` 模拟模型服务，覆盖流式解析、非流式解析、HTTP 错误处理、角色枚举与限流器，无需真实 API Key。
