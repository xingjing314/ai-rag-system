# AI RAG System

一个基于 **Java 21 + Spring Boot + Ollama + Milvus** 的本地 RAG 工程项目。

本项目不是一个简单 Demo，而是通过一个真实可运行的 RAG 系统，系统性落地 Java 后端工程中的设计模式与 AI 工程化结构。

当前项目处于：

```text
W3：Spring Boot 工程化与项目收尾阶段
```

阶段目标：

```text
把 Java RAG 架构代码工程化成可通过 HTTP 调用的 Spring Boot 服务。
```

---

## 1. 项目目标

本项目用于学习和实践：

- Java 版 RAG 最小闭环
- Spring Boot 工程化分层
- Ollama 本地 Embedding / LLM 调用
- Milvus 向量数据库入库与检索
- Adapter / Strategy / Facade / Builder / Pipeline / Decorator / Repository 等设计模式
- Trace / Golden Query / API DTO / 统一异常处理等 AI 工程化能力

最终目标不是“写一个能跑的 RAG Demo”，而是逐步形成一个：

```text
可运行
可替换
可扩展
可观测
可测试
可服务化
```

的 Java RAG 工程雏形。

---

## 2. 当前系统能力

当前系统已经具备：

- Markdown 文档读取
- Chunk 切分策略
- Ollama Embedding 接入
- Milvus 向量入库
- Milvus 语义检索
- Prompt 构造
- Ollama LLM 生成
- Spring Boot HTTP API
- application.yml 配置外置化
- API DTO 分层
- 统一异常处理
- Trace 基础设施
- Golden Query 回归测试雏形
- 设计模式映射文档

---

## 3. 技术栈

| 类型 | 技术 |
|---|---|
| JDK | Java 21 |
| Web 框架 | Spring Boot 3.2.5 |
| 构建工具 | Maven |
| Embedding | Ollama + bge-m3 |
| LLM | Ollama + gpt-oss:20b |
| 向量数据库 | Milvus 2.4.x |
| 文档格式 | Markdown |
| 系统环境 | Ubuntu 24.04 |
| 容器环境 | Docker / Docker Compose |

---

## 4. 系统总览

当前系统有两条主链路。

### 4.1 问答链路

```text
HTTP Client
   ↓
RagController
   ↓
RagAskRequest
   ↓
RagFacade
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

对应能力：

```text
Question
  ↓
Embedding
  ↓
Vector Search
  ↓
Prompt Build
  ↓
LLM Generate
  ↓
Answer
```

### 4.2 入库链路

```text
HTTP Client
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

对应能力：

```text
Document
  ↓
Chunk
  ↓
Embedding
  ↓
Milvus Insert
```

---

## 5. 项目结构

```text
src/main/java/com/ai/rag
├── Application.java
├── api
│   ├── RagController.java
│   ├── IngestionController.java
│   ├── dto
│   │   ├── RagAskRequest.java
│   │   ├── RagAskResponse.java
│   │   ├── IngestionLoadRequest.java
│   │   └── IngestionLoadResponse.java
│   └── error
│       ├── ApiErrorResponse.java
│       ├── ErrorType.java
│       └── GlobalExceptionHandler.java
├── config
│   ├── RagProperties.java
│   └── RagBeanConfig.java
├── embedding
│   ├── EmbeddingService.java
│   └── OllamaEmbeddingService.java
├── llm
│   ├── LlmService.java
│   └── OllamaLlmService.java
├── loader
│   └── DocumentLoader.java
├── prompt
│   ├── PromptService.java
│   └── PromptBuilder.java
├── vector
│   ├── VectorStore.java
│   ├── MilvusVectorStore.java
│   ├── MilvusConnection.java
│   └── MilvusSchema.java
└── refactor
    ├── builder
    ├── chunk
    ├── config
    ├── facade
    ├── golden
    ├── ingestion
    ├── model
    ├── pipeline
    ├── retriever
    └── trace
```

测试 / demo 类位于：

```text
src/test/java
```

文档位于：

```text
docs
```

---

## 6. 包结构说明

### 6.1 Spring Boot 工程入口层

```text
com.ai.rag
com.ai.rag.api
com.ai.rag.api.dto
com.ai.rag.api.error
com.ai.rag.config
```

职责：

- Spring Boot 启动
- HTTP Controller
- API 请求 / 响应 DTO
- 统一异常处理
- 配置绑定与 Bean 装配

### 6.2 外部系统适配层

```text
com.ai.rag.embedding
com.ai.rag.llm
com.ai.rag.vector
com.ai.rag.loader
com.ai.rag.prompt
```

职责：

- 适配 Ollama
- 适配 Milvus
- 读取本地文档
- 构造 Prompt

这一层主要对应 Adapter / Port 思想。

### 6.3 RAG 应用内核层

```text
com.ai.rag.refactor.*
```

职责：

- RAG 系统组装
- 问答流程编排
- 入库流程编排
- 检索增强
- Chunk 策略
- Trace 子系统
- Golden Query 测试雏形

---

## 7. 外部依赖启动

### 7.1 启动 Milvus

进入 Milvus Docker Compose 目录：

```bash
cd /data/ai-stack/milvus
docker compose up -d
```

检查容器：

```bash
docker ps
```

需要看到：

```text
milvus
etcd
minio
```

检查 Milvus 端口：

```bash
ss -tlnp | grep 19530
```

如果能看到 `19530` 端口监听，说明 Milvus 基本正常。

### 7.2 检查 Ollama

```bash
ollama list
```

需要至少存在：

```text
bge-m3
gpt-oss:20b
```

如果缺少模型：

```bash
ollama pull bge-m3
ollama pull gpt-oss:20b
```

---

## 8. 配置文件

配置文件路径：

```text
src/main/resources/application.yml
```

示例：

```yaml
server:
  port: 8080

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

配置链路：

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

说明：

- `rag.top-k` 控制检索返回的上下文数量
- `rag.embedding.model` 控制 Embedding 模型
- `rag.llm.model` 控制生成模型
- `rag.chunk.type` 控制 Chunk 策略
- `rag.chunk.max-chars` 控制 Chunk 最大长度

---

## 9. 编译项目

编译正式代码：

```bash
mvn clean compile
```

编译测试代码：

```bash
mvn test-compile
```

---

## 10. 启动 Spring Boot 服务

```bash
mvn spring-boot:run
```

启动成功后，应看到类似：

```text
Tomcat started on port 8080
Started Application
```

---

## 11. API 使用说明

### 11.1 RAG 问答接口

接口：

```text
POST /api/rag/ask
```

请求：

```bash
curl -s -X POST http://localhost:8080/api/rag/ask \
  -H "Content-Type: application/json" \
  -d '{"question":"什么是信息化？"}' | jq
```

返回示例：

```json
{
  "traceId": "...",
  "question": "什么是信息化？",
  "contexts": [
    "..."
  ],
  "answer": "..."
}
```

### 11.2 文档入库接口

接口：

```text
POST /api/ingestion/load
```

请求：

```bash
DOC_ID="api_test_$(date +%s)"

curl -s -X POST http://localhost:8080/api/ingestion/load \
  -H "Content-Type: application/json" \
  -d "{\"documentId\":\"$DOC_ID\",\"path\":\"docs/informationization.md\"}" | jq
```

返回示例：

```json
{
  "documentId": "api_test_...",
  "path": "docs/informationization.md",
  "chunkCount": 8
}
```

注意：

当前阶段还没有实现幂等入库，不要重复使用同一个 `documentId`。

---

## 12. 错误响应

### 12.1 空问题

```bash
curl -s -o /tmp/rag_bad_request.json -w "%{http_code}\n" \
  -X POST http://localhost:8080/api/rag/ask \
  -H "Content-Type: application/json" \
  -d '{"question":""}'

cat /tmp/rag_bad_request.json | jq
```

预期状态码：

```text
400
```

返回：

```json
{
  "success": false,
  "errorType": "VALIDATION_ERROR",
  "message": "question must not be blank",
  "path": "/api/rag/ask",
  "timestamp": "..."
}
```

### 12.2 文件不存在

```bash
curl -s -o /tmp/ingestion_not_found.json -w "%{http_code}\n" \
  -X POST http://localhost:8080/api/ingestion/load \
  -H "Content-Type: application/json" \
  -d '{"documentId":"bad_doc","path":"docs/not_exists.md"}'

cat /tmp/ingestion_not_found.json | jq
```

预期状态码：

```text
404
```

返回：

```json
{
  "success": false,
  "errorType": "FILE_NOT_FOUND",
  "message": "file not found: docs/not_exists.md",
  "path": "/api/ingestion/load",
  "timestamp": "..."
}
```

---

## 13. 当前落地的设计模式

| 模式 / 思想 | 对应位置 |
|---|---|
| Adapter | OllamaEmbeddingService / MilvusVectorStore / OllamaLlmService |
| Strategy | ChunkStrategy / FixedSizeChunkStrategy / MarkdownChunkStrategy |
| Facade | RagFacade |
| Builder | RagBuilder / RagConfig |
| Pipeline | RagPipeline / IngestionPipeline |
| Decorator | CacheRetriever / TracingEmbeddingService / TracingVectorStore / TracingPromptService / TracingLlmService |
| Repository | TraceRepository / InMemoryTraceRepository |
| Hook / Interceptor | StepExecutor / RagTraceHook |
| DTO | RagAskRequest / RagAskResponse / IngestionLoadRequest / IngestionLoadResponse |
| Golden Query | GoldenQueryEvaluator |

详细说明见：

```text
docs/pattern-map.md
docs/package-structure.md
docs/demo-test-structure.md
```

---

## 14. Trace 子系统说明

当前 Trace 子系统已经支持：

- 记录 RAG 步骤
- 记录 START / SUCCESS / ERROR
- 记录输入摘要
- 记录输出摘要
- 记录耗时
- 控制台输出
- 内存 Repository 存储
- Replay 回放
- Query 查询
- Metrics 统计

核心结构：

```text
StepExecutor
   ↓
RagTraceHook
   ↓
SinkRagTraceHook
   ↓
RagTraceSink
   ├── ConsoleRagTraceSink
   └── RepositoryTraceSink
           ↓
      TraceRepository
           ↓
      InMemoryTraceRepository
```

注意：

Trace 是旁路系统，不是 RAG 主链路。当前阶段已收敛，不继续扩展。

---

## 15. Golden Query 说明

Golden Query 用于验证 RAG 检索质量是否退化。

基本思路：

```text
固定问题
   ↓
RagFacade.ask()
   ↓
检查 contexts 是否包含预期关键词
   ↓
输出 PASS / FAIL
```

它用于验证：

- ChunkStrategy 改动是否影响检索
- Embedding 模型变化是否影响召回
- topK 调整是否影响结果
- Retriever 增强是否破坏主链路

---

## 16. 当前系统边界

当前系统已经是 Spring Boot RAG 服务雏形，但还不是完整生产系统。

已经完成：

- RAG 问答
- 文档入库
- 配置外置化
- API DTO
- 异常处理
- Trace 基础设施
- Golden Query 雏形
- 设计模式标注文档

尚未完成：

- 文件上传
- 文档元数据表
- 幂等入库
- 文档删除 / 更新
- 用户隔离
- 权限认证
- OpenAPI 文档
- 生产级缓存
- 持久化 Trace
- Docker Compose 一键启动全部服务
- JUnit / 集成测试自动化
- Agent / Memory / Checkpoint

---

## 17. 快速启动流程

完整启动顺序：

```bash
# 1. 启动 Milvus
cd /data/ai-stack/milvus
docker compose up -d

# 2. 检查 Ollama 模型
ollama list

# 3. 启动 Spring Boot
cd /data/projects/ai-rag-system
mvn spring-boot:run

# 4. 测试问答 API
curl -s -X POST http://localhost:8080/api/rag/ask \
  -H "Content-Type: application/json" \
  -d '{"question":"什么是信息化？"}' | jq
```

---

## 18. 常见问题

### 18.1 Milvus 连接超时

常见报错：

```text
DEADLINE_EXCEEDED
waiting_for_connection
```

处理：

```bash
cd /data/ai-stack/milvus
docker compose up -d
docker ps
ss -tlnp | grep 19530
```

### 18.2 Ollama 返回 400

可能原因：

- JSON 手动拼接错误
- prompt 中存在换行、引号等特殊字符
- 模型名写错
- Ollama 服务未启动

当前代码已使用 `ObjectMapper` 序列化请求体，避免手拼 JSON。

### 18.3 重复入库

当前 chunkId 规则：

```text
documentId + "_chunk_" + index
```

重复使用同一个 `documentId` 可能导致主键冲突或重复数据问题。

临时处理方式：

```bash
DOC_ID="api_test_$(date +%s)"
```

后续可实现：

- delete by documentId
- upsert
- content hash id
- 文档元数据表

---

## 19. 当前阶段定位

当前项目处于：

```text
W3：Spring Boot 工程化与项目收尾阶段
```

W1 完成：

```text
Java RAG 最小闭环
```

W2 完成：

```text
设计模式增强、Trace、Golden Query、IngestionPipeline
```

W3 完成：

```text
Spring Boot API、配置外置化、DTO 分层、统一异常处理、项目文档化
```

---

## 20. 下一步方向

后续优先级建议：

1. 环境启动检查清单
2. 项目最终架构图
3. 旧 demo / test 类进一步整理
4. 幂等入库
5. 文件上传
6. OpenAPI 文档
7. JUnit / 集成测试
8. Agent / Memory / Checkpoint / Workflow
