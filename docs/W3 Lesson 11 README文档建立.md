进入 **W3 - Lesson 11：README.md 使用说明**

这一课不写 Java 代码，只做一件事：

> 给当前 Spring Boot Java RAG 项目写一份“别人能看懂、自己以后也能快速启动”的 README。

这一步很重要。因为一个工程项目如果没有 README，过几周你自己回来都会忘记：

```text
Milvus 怎么启动？
Ollama 需要哪些模型？
Spring Boot 怎么启动？
API 怎么调用？
项目结构是什么？
```

---

# 1. 先进入项目目录

```bash
cd /data/projects/ai-rag-system
```

---

# 2. 创建 README.md

执行：

````bash
cat > README.md <<'EOF'
# AI RAG System

一个基于 Java 21 + Spring Boot + Ollama + Milvus 的本地 RAG 工程项目。

当前项目目标不是简单 Demo，而是通过一个真实可运行的 RAG 系统，学习和落地：

- Adapter
- Strategy
- Facade
- Builder
- Pipeline
- Decorator
- Repository
- Hook / Trace
- Spring Boot 工程化分层

---

## 1. 当前系统能力

当前系统已经具备：

- Markdown 文档读取
- Chunk 切分策略
- Ollama Embedding
- Milvus 向量入库
- Milvus 语义检索
- Prompt 构造
- Ollama LLM 生成
- Spring Boot HTTP API
- application.yml 配置外置化
- 统一异常处理
- Trace 基础设施
- Golden Query 回归测试雏形

---

## 2. 技术栈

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

---

## 3. 项目结构

```text
src/main/java/com/ai/rag
├── Application.java
├── api
│   ├── RagController.java
│   ├── IngestionController.java
│   ├── dto
│   └── error
├── config
│   ├── RagProperties.java
│   └── RagBeanConfig.java
├── embedding
├── llm
├── loader
├── prompt
├── vector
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
````

测试 / demo 类位于：

```text
src/test/java
```

文档位于：

```text
docs
```

---

## 4. 外部依赖启动

### 4.1 启动 Milvus

```bash
cd /data/ai-stack/milvus
docker compose up -d
docker ps
```

需要看到：

```text
milvus
etcd
minio
```

并确认 Milvus 端口：

```bash
ss -tlnp | grep 19530
```

---

### 4.2 检查 Ollama

```bash
ollama list
```

需要至少存在：

```text
bge-m3
gpt-oss:20b
```

如果缺少模型，需要先拉取：

```bash
ollama pull bge-m3
ollama pull gpt-oss:20b
```

---

## 5. 配置文件

配置文件路径：

```text
src/main/resources/application.yml
```

示例配置：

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

---

## 6. 编译项目

```bash
mvn clean compile
```

如果需要验证测试代码也能编译：

```bash
mvn test-compile
```

---

## 7. 启动服务

```bash
mvn spring-boot:run
```

启动成功后，应看到类似：

```text
Tomcat started on port 8080
Started Application
```

---

## 8. API 使用说明

### 8.1 RAG 问答接口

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

---

### 8.2 文档入库接口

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

不要重复使用同一个 `documentId`，因为当前阶段还没有实现幂等入库。

---

## 9. 错误响应

### 9.1 空问题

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

---

### 9.2 文件不存在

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

## 10. 当前已经落地的设计模式

| 模式 / 思想            | 对应位置                                                           |
| ------------------ | -------------------------------------------------------------- |
| Adapter            | OllamaEmbeddingService / MilvusVectorStore / OllamaLlmService  |
| Strategy           | ChunkStrategy / FixedSizeChunkStrategy / MarkdownChunkStrategy |
| Facade             | RagFacade                                                      |
| Builder            | RagBuilder / RagConfig                                         |
| Pipeline           | RagPipeline / IngestionPipeline                                |
| Decorator          | CacheRetriever / TracingXXX                                    |
| Repository         | TraceRepository / InMemoryTraceRepository                      |
| Hook / Interceptor | StepExecutor / RagTraceHook                                    |
| DTO                | API Request / Response DTO                                     |
| Golden Query       | GoldenQueryEvaluator                                           |

详细说明见：

```text
docs/pattern-map.md
docs/package-structure.md
docs/demo-test-structure.md
```

---

## 11. 当前系统边界

当前系统已经是一个 Spring Boot RAG 服务雏形，但还不是完整生产系统。

已经完成：

* RAG 问答
* 文档入库
* 配置外置化
* API DTO
* 异常处理
* Trace 基础设施
* Golden Query 雏形

后续可继续增强：

* 文件上传
* 文档元数据表
* 幂等入库
* 文档删除 / 更新
* OpenAPI 文档
* 生产级缓存
* 持久化 Trace
* Docker Compose 一键启动
* JUnit / 集成测试
* Agent / Memory / Checkpoint

---

## 12. 快速启动流程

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

## 13. 项目阶段定位

当前项目处于：

```text
W3：Spring Boot 工程化与项目收尾阶段
```

阶段目标：

```text
把 Java RAG 架构代码工程化成可通过 HTTP 调用的 Spring Boot 服务。
```

EOF

````

---

# 3. 检查 README

执行：

```bash
head -60 README.md
````

确认能看到：

```text
# AI RAG System
```

再看文件末尾：

```bash
tail -40 README.md
```

---

# 4. 本课验收标准

这四点成立就通过：

```text
1. README.md 存在
2. README 中包含环境依赖启动方式
3. README 中包含 API 调用示例
4. README 中说明了当前项目阶段和设计模式位置
```

---

# 5. 这一课的意义

README 不是形式主义。

它解决的是工程项目里非常现实的问题：

```text
别人怎么启动？
自己以后怎么恢复上下文？
接口怎么调用？
依赖服务有哪些？
当前系统做到哪一步？
下一步还缺什么？
```

到这里，你的项目已经更像一个可交付的 Spring Boot RAG 工程，而不是一堆散落的课程代码。

下一课进入：

```text
W3 - Lesson 12：环境启动检查清单
```

