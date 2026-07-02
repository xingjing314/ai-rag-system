进入 **W3 - Lesson 8：Spring Boot RAG 架构总结**

这节课不写新代码。

目标只有一个：

> 把 W3 已经完成的 Spring Boot 工程化结构收敛成一张清晰架构图，并明确它和 W1 / W2 的关系。

---

# 1. W3 到底完成了什么？

W1 阶段，我们完成的是：

```text
Java RAG 最小闭环
```

也就是：

```text
Question
  ↓
Embedding
  ↓
Milvus Search
  ↓
Prompt
  ↓
LLM
  ↓
Answer
```

W2 阶段，我们完成的是：

```text
RAG 内核增强
```

包括：

```text
ChunkStrategy
IngestionPipeline
CacheRetriever
Trace 子系统
Golden Query
pattern-map.md
```

W3 阶段，我们完成的是：

```text
Spring Boot 服务化
```

也就是把原来的 main 方法系统，升级成：

```text
HTTP API 可调用的 Java RAG 服务
```

---

# 2. 当前 Spring Boot 总架构

现在系统整体结构可以收敛成：

```text
HTTP Client / curl / 前端
        ↓
Spring Boot Controller
        ↓
API DTO
        ↓
RagFacade / IngestionPipeline
        ↓
RAG 核心应用层
        ↓
Adapter 层
        ↓
Ollama / Milvus / 本地文件
```

更具体一点：

```text
POST /api/rag/ask
        ↓
RagController
        ↓
RagAskRequest
        ↓
RagFacade.ask()
        ↓
RagPipeline
        ↓
CacheRetriever
        ↓
VectorStoreRetriever
        ↓
EmbeddingService
        ↓
VectorStore
        ↓
PromptService
        ↓
LlmService
        ↓
RagAskResponse
```

入库链路是：

```text
POST /api/ingestion/load
        ↓
IngestionController
        ↓
IngestionLoadRequest
        ↓
IngestionPipeline
        ↓
DocumentLoader
        ↓
ChunkStrategy
        ↓
EmbeddingService
        ↓
VectorStore.insert()
        ↓
IngestionLoadResponse
```

---

# 3. 配置链路

W3 第一件关键事，是把配置从 Java 硬编码里拿出来。

现在配置链路是：

```text
application.yml
        ↓
RagProperties
        ↓
RagConfig
        ↓
RagBuilder
        ↓
RagFacade / IngestionPipeline
```

也就是说：

```yaml
rag:
  top-k: 3
  embedding:
    endpoint: http://localhost:11434/api/embeddings
    model: bge-m3
  llm:
    endpoint: http://localhost:11434/api/generate
    model: gpt-oss:20b
  chunk:
    type: markdown
    max-chars: 300
```

不再散落在代码各处。

这一点非常重要。

因为以后你要换：

```text
embedding model
llm model
topK
chunk strategy
endpoint
```

优先改配置，而不是改业务代码。

---

# 4. Bean 装配链路

现在 Spring Boot 负责创建核心对象：

```text
RagBeanConfig
   ├── TraceRepository Bean
   ├── RagFacade Bean
   ├── DocumentLoader Bean
   ├── ChunkStrategy Bean
   ├── EmbeddingService Bean
   ├── VectorStore Bean
   └── IngestionPipeline Bean
```

以前是：

```java
new RagBuilder().build()
```

现在是：

```text
Spring 容器启动
   ↓
读取 application.yml
   ↓
创建 RagProperties
   ↓
执行 RagBeanConfig
   ↓
注册 RagFacade / IngestionPipeline
   ↓
Controller 注入使用
```

这说明系统已经从：

```text
手动组装
```

升级为：

```text
容器托管
```

---

# 5. Controller 层职责

现在 Controller 只做 HTTP 层工作。

## RagController

```text
POST /api/rag/ask
```

职责：

```text
接收 question
校验 question
调用 RagFacade
返回 RagAskResponse
```

它不做：

```text
embedding
vector search
prompt build
llm generate
trace
builder
```

这是正确的。

## IngestionController

```text
POST /api/ingestion/load
```

职责：

```text
接收 documentId / path
校验参数
调用 IngestionPipeline
返回 IngestionLoadResponse
```

它不做：

```text
读文件
切 chunk
向量化
写 Milvus
```

这也是正确的。

---

# 6. DTO 分层

W3 做了一个非常重要的工程动作：

```text
内部模型 和 API 模型 分开
```

现在有三类对象。

## API 请求 DTO

```text
RagAskRequest
IngestionLoadRequest
```

用于接收 HTTP JSON。

## API 响应 DTO

```text
RagAskResponse
IngestionLoadResponse
```

用于返回给外部调用方。

## 内部运行模型

```text
RagContext
RagResponse
IngestionResult
```

用于系统内部运行。

这样做的好处是：

```text
内部结构可以演进
外部 API 契约可以保持稳定
```

比如以后 `RagContext` 里增加：

```text
prompt
traceEvents
tokenUsage
retrievalScores
```

不代表 API 一定要全部暴露。

---

# 7. 异常处理链路

现在异常处理已经统一了。

结构是：

```text
Controller / Pipeline / Adapter 抛出异常
        ↓
GlobalExceptionHandler
        ↓
ApiErrorResponse
        ↓
标准 HTTP 错误响应
```

例如：

空 question：

```json
{
  "success": false,
  "errorType": "VALIDATION_ERROR",
  "message": "question must not be blank",
  "path": "/api/rag/ask",
  "timestamp": "..."
}
```

文件不存在：

```json
{
  "success": false,
  "errorType": "FILE_NOT_FOUND",
  "message": "file not found: docs/not_exists.md",
  "path": "/api/ingestion/load",
  "timestamp": "..."
}
```

这说明系统已经具备基本的 API 错误治理能力。

---

# 8. 当前已经具备的 API 能力

目前至少有两个正式接口：

## 问答接口

```text
POST /api/rag/ask
```

请求：

```json
{
  "question": "什么是信息化？"
}
```

返回：

```json
{
  "traceId": "...",
  "question": "什么是信息化？",
  "contexts": [...],
  "answer": "..."
}
```

## 入库接口

```text
POST /api/ingestion/load
```

请求：

```json
{
  "documentId": "informationization_api_v1",
  "path": "docs/informationization.md"
}
```

返回：

```json
{
  "documentId": "informationization_api_v1",
  "path": "docs/informationization.md",
  "chunkCount": 8
}
```

这说明你的系统现在已经不是只能在 IDEA 里跑 main 方法，而是真正可以通过 HTTP 被调用。

---

# 9. 当前系统里的设计模式位置

W3 没有废掉 W1 / W2 的设计模式，反而是把它们放进真实后端工程里。

现在这些模式仍然成立：

```text
Adapter:
  OllamaEmbeddingService
  MilvusVectorStore
  OllamaLlmService

Strategy:
  ChunkStrategy
  FixedSizeChunkStrategy
  MarkdownChunkStrategy

Facade:
  RagFacade

Builder:
  RagBuilder
  RagConfig

Pipeline:
  RagPipeline
  IngestionPipeline

Decorator:
  CacheRetriever
  TracingEmbeddingService
  TracingVectorStore
  TracingPromptService
  TracingLlmService

Repository:
  TraceRepository
  InMemoryTraceRepository

DTO:
  RagAskRequest
  RagAskResponse
  IngestionLoadRequest
  IngestionLoadResponse
```

也就是说，W3 的价值是：

> 让设计模式不再停留在类图里，而是进入 Spring Boot 工程运行结构里。

---

# 10. 当前系统边界

现在你的系统可以称为：

```text
Spring Boot Java RAG 工程雏形
```

它已经具备：

```text
文档入库
向量化
Milvus 存储
语义检索
Prompt 构造
LLM 生成
HTTP API
配置外置化
统一异常处理
Trace 基础设施
Golden Query 雏形
```

但它还不是完整生产系统。

还缺：

```text
文件上传
真实数据库
文档元数据表
幂等入库
delete / update 文档
用户隔离
权限认证
分页查询
日志框架规范化
Docker Compose 一键启动
OpenAPI 文档
生产级缓存
生产级 Trace
CI 测试
```

这些不是现在没做好，而是下一阶段才该做。

---

# 11. W3 最终架构图

可以把当前系统记成这张图：

```text
                 ┌──────────────────────┐
                 │      HTTP Client     │
                 └──────────┬───────────┘
                            │
          ┌─────────────────┴─────────────────┐
          │                                   │
          ▼                                   ▼
┌──────────────────┐              ┌──────────────────────┐
│  RagController   │              │ IngestionController  │
└────────┬─────────┘              └──────────┬───────────┘
         │                                   │
         ▼                                   ▼
┌──────────────────┐              ┌──────────────────────┐
│  RagAskRequest   │              │ IngestionLoadRequest │
│  RagAskResponse  │              │ IngestionLoadResponse│
└────────┬─────────┘              └──────────┬───────────┘
         │                                   │
         ▼                                   ▼
┌──────────────────┐              ┌──────────────────────┐
│    RagFacade     │              │  IngestionPipeline   │
└────────┬─────────┘              └──────────┬───────────┘
         │                                   │
         ▼                                   ▼
┌──────────────────┐              ┌──────────────────────┐
│   RagPipeline    │              │    DocumentLoader    │
└────────┬─────────┘              └──────────┬───────────┘
         │                                   ▼
         ▼                         ┌──────────────────────┐
┌──────────────────┐              │    ChunkStrategy     │
│    Retriever     │              └──────────┬───────────┘
└────────┬─────────┘                         ▼
         ▼                         ┌──────────────────────┐
┌──────────────────┐              │   EmbeddingService   │
│ CacheRetriever   │              └──────────┬───────────┘
└────────┬─────────┘                         ▼
         ▼                         ┌──────────────────────┐
┌──────────────────┐              │     VectorStore      │
│VectorStoreRetriever│            └──────────┬───────────┘
└────────┬─────────┘                         ▼
         ▼                         ┌──────────────────────┐
┌──────────────────┐              │        Milvus        │
│ EmbeddingService │              └──────────────────────┘
└────────┬─────────┘
         ▼
┌──────────────────┐
│   VectorStore    │
└────────┬─────────┘
         ▼
┌──────────────────┐
│  PromptService   │
└────────┬─────────┘
         ▼
┌──────────────────┐
│    LlmService    │
└────────┬─────────┘
         ▼
┌──────────────────┐
│   RagResponse    │
└──────────────────┘
```

---

# 12. W3 验收清单

你现在可以用这个清单判断 W3 是否完成：

```text
1. application.yml 存在，并能读取 rag 配置
2. RagProperties 能绑定配置
3. RagBeanConfig 能创建 RagFacade / IngestionPipeline
4. /api/rag/ask 能返回 200
5. /api/ingestion/load 能返回 200
6. 空 question 返回 400
7. 不存在文件返回 404
8. Controller 使用 API DTO
9. Controller 不 new RagBuilder
10. Controller 不直接处理 RAG 内部流程
```

如果这些成立，W3 完成。

---

# 13. W3 一句话总结

W3 的本质是：

> 把 W1 / W2 中已经设计好的 RAG 内核，放进 Spring Boot 工程结构里，让它成为一个可通过 HTTP 调用、配置可外置、错误可治理的后端服务。

你现在已经从：

```text
本地 Java RAG demo
```

走到了：

```text
Spring Boot RAG 服务雏形
```

---

# 14. 下一阶段建议

接下来不要马上跳 Agent。

我建议进入一个短的 **W4：工程收尾与项目清理阶段**。

因为现在代码已经比较多了，需要整理一次。

W4 可以安排成：

```text
W4 - Lesson 1：项目目录整理与包结构复盘
W4 - Lesson 2：删除/归档旧 demo 类
W4 - Lesson 3：README.md 使用说明
W4 - Lesson 4：Docker / Milvus / Ollama 启动检查脚本
W4 - Lesson 5：W1-W4 总结：Java RAG 工程版最终架构图
```

之后再进入：

```text
Agent / Memory / Checkpoint / Workflow
```

会更稳。

