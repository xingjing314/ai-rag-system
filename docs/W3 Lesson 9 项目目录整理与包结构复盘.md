进入 **W3 - Lesson 9：项目目录整理与包结构复盘**。

这一课**不改 Java 代码、不移动文件、不改包名**。
目标只有一个：

> 先把当前项目里的包结构、职责边界、哪些是正式代码、哪些是教学 demo，整理清楚。

因为现在代码已经很多了，如果直接开始移动类，很容易把能跑的系统改坏。今天只做**结构盘点 + 文档化**。

---

# 1. 先查看当前目录结构

进入项目目录：

```bash
cd /data/projects/ai-rag-system
```

执行：

```bash
find src/main/java/com/ai/rag -type d | sort
```

再执行：

```bash
find src/main/java/com/ai/rag -type f | sort
```

你先看一下当前项目里到底有哪些包和类。

我们现在大概会看到这些包：

```text
com.ai.rag
com.ai.rag.api
com.ai.rag.api.dto
com.ai.rag.api.error
com.ai.rag.config
com.ai.rag.embedding
com.ai.rag.llm
com.ai.rag.loader
com.ai.rag.prompt
com.ai.rag.vector
com.ai.rag.refactor.builder
com.ai.rag.refactor.chunk
com.ai.rag.refactor.config
com.ai.rag.refactor.demo
com.ai.rag.refactor.facade
com.ai.rag.refactor.golden
com.ai.rag.refactor.ingestion
com.ai.rag.refactor.model
com.ai.rag.refactor.pipeline
com.ai.rag.refactor.retriever
com.ai.rag.refactor.trace
```

注意：如果你的实际输出略有不同，没关系。我们今天的目标是建立“包结构认知”。

---

# 2. 当前包结构分层判断

现在项目里有三类代码。

## 第一类：Spring Boot 工程入口层

```text
com.ai.rag
com.ai.rag.api
com.ai.rag.api.dto
com.ai.rag.api.error
com.ai.rag.config
```

职责是：

```text
Application.java              Spring Boot 启动入口
api/                          HTTP Controller
api/dto/                      API 请求/响应 DTO
api/error/                    统一异常处理
config/                       Spring Bean 装配、配置绑定
```

这一层是 W3 新增的 Spring Boot 工程化层。

---

## 第二类：外部系统适配层

```text
com.ai.rag.embedding
com.ai.rag.llm
com.ai.rag.vector
com.ai.rag.loader
com.ai.rag.prompt
```

职责是：

```text
embedding/                    Embedding 接口与 Ollama 实现
llm/                          LLM 接口与 Ollama 实现
vector/                       VectorStore 接口与 Milvus 实现
loader/                       文档读取
prompt/                       Prompt 构造
```

这一层本质上是 Adapter / Port 层。

它负责隔离外部系统：

```text
Ollama
Milvus
本地文件
```

---

## 第三类：RAG 应用内核层

```text
com.ai.rag.refactor.builder
com.ai.rag.refactor.config
com.ai.rag.refactor.facade
com.ai.rag.refactor.pipeline
com.ai.rag.refactor.retriever
com.ai.rag.refactor.ingestion
com.ai.rag.refactor.chunk
com.ai.rag.refactor.model
com.ai.rag.refactor.trace
com.ai.rag.refactor.golden
```

职责是：

```text
builder/                      RagBuilder
config/                       RagConfig
facade/                       RagFacade
pipeline/                     RagPipeline
retriever/                    Retriever / CacheRetriever / VectorStoreRetriever
ingestion/                    IngestionPipeline
chunk/                        ChunkStrategy
model/                        RagContext / RagResponse
trace/                        Trace 子系统
golden/                       Golden Query 测试雏形
```

这一层是我们 W1 / W2 形成的核心架构代码。

---

# 3. 关于 `refactor` 包名的判断

现在有一个现实问题：

```text
com.ai.rag.refactor
```

这个包名从“课程过程”看是合理的，因为它表示：

> 这些类是从原始散乱 RAG 代码重构出来的架构型代码。

但是从“最终生产项目”看，`refactor` 不是最理想的包名。生产项目里更常见的是：

```text
com.ai.rag.application
com.ai.rag.core
com.ai.rag.domain
com.ai.rag.service
```

但今天**不建议马上改包名**。

原因很简单：

```text
1. 当前系统已经能跑
2. 改包名会牵连大量 import
3. 现在重点是课程收尾，不是大规模重命名
4. 下一课会先归档 demo 类，再决定是否重命名
```

所以当前结论是：

```text
refactor 包名：教学阶段可接受
生产阶段：后续可以重命名为 application 或 core
今天：不改
```

---

# 4. 创建包结构说明文档

现在我们创建一个文档，用来记录当前包结构。

执行：

````bash
mkdir -p docs
cat > docs/package-structure.md <<'EOF'
# Java RAG 项目包结构说明

## 1. 当前项目定位

本项目当前处于 W3：Spring Boot 工程化阶段。

系统已经完成：

- Java RAG 最小闭环
- 设计模式增强
- Trace 基础设施
- Golden Query 雏形
- Spring Boot API
- 配置外置化
- 统一异常处理

当前目标是对项目结构进行整理和复盘，为后续继续演进做准备。

---

## 2. Spring Boot 工程入口层

### com.ai.rag

主要类：

- Application

职责：

- Spring Boot 启动入口
- 扫描配置类
- 启动 Web 服务

---

### com.ai.rag.api

主要类：

- RagController
- IngestionController

职责：

- 接收 HTTP 请求
- 调用应用层入口
- 返回 API DTO
- 不直接处理 RAG 内部流程

---

### com.ai.rag.api.dto

主要类：

- RagAskRequest
- RagAskResponse
- IngestionLoadRequest
- IngestionLoadResponse

职责：

- 定义 HTTP API 请求和响应结构
- 隔离外部 API 契约和内部模型

---

### com.ai.rag.api.error

主要类：

- ApiErrorResponse
- ErrorType
- GlobalExceptionHandler

职责：

- 统一异常处理
- 返回标准错误 JSON
- 隔离底层异常和 HTTP 响应

---

### com.ai.rag.config

主要类：

- RagProperties
- RagBeanConfig

职责：

- 读取 application.yml
- 创建 Spring Bean
- 把 RagFacade / IngestionPipeline 交给 Spring 管理

---

## 3. 外部系统适配层

### com.ai.rag.embedding

主要类：

- EmbeddingService
- OllamaEmbeddingService

职责：

- 定义文本向量化接口
- 调用 Ollama embedding API

设计模式：

- Adapter

---

### com.ai.rag.llm

主要类：

- LlmService
- OllamaLlmService

职责：

- 定义 LLM 生成接口
- 调用 Ollama generate API

设计模式：

- Adapter

---

### com.ai.rag.vector

主要类：

- VectorStore
- MilvusVectorStore
- MilvusConnection
- MilvusSchema

职责：

- 定义向量存储接口
- 适配 Milvus Java SDK
- 提供 insert / search 能力

设计模式：

- Adapter

---

### com.ai.rag.loader

主要类：

- DocumentLoader

职责：

- 读取本地文档内容
- 不负责决定如何切 chunk

---

### com.ai.rag.prompt

主要类：

- PromptService
- PromptBuilder

职责：

- 把 question + contexts 构造成 prompt

---

## 4. RAG 应用内核层

### com.ai.rag.refactor.config

主要类：

- RagConfig

职责：

- RAG 系统内部配置对象
- 不直接依赖 Spring Boot

---

### com.ai.rag.refactor.builder

主要类：

- RagBuilder

职责：

- 根据 RagConfig 组装完整 RAG 系统
- 创建 RagFacade

设计模式：

- Builder

---

### com.ai.rag.refactor.facade

主要类：

- RagFacade

职责：

- 对外提供统一 RAG 问答入口
- 暴露 ask / answer

设计模式：

- Facade

---

### com.ai.rag.refactor.pipeline

主要类：

- RagPipeline

职责：

- 编排问答主流程
- Retriever → PromptService → LlmService → RagResponse

设计模式：

- Pipeline

---

### com.ai.rag.refactor.retriever

主要类：

- Retriever
- VectorStoreRetriever
- CacheRetriever
- LoggingRetriever

职责：

- 定义检索接口
- 实现向量检索
- 提供缓存增强

设计模式：

- Decorator
- Adapter 组合

---

### com.ai.rag.refactor.chunk

主要类：

- ChunkStrategy
- FixedSizeChunkStrategy
- MarkdownChunkStrategy

职责：

- 定义文档切分策略
- 支持不同 chunk 算法切换

设计模式：

- Strategy

---

### com.ai.rag.refactor.ingestion

主要类：

- IngestionPipeline
- IngestionResult

职责：

- 编排文档入库流程
- DocumentLoader → ChunkStrategy → EmbeddingService → VectorStore

设计模式：

- Pipeline
- Strategy

---

### com.ai.rag.refactor.model

主要类：

- RagContext
- RagResponse

职责：

- 保存一次 RAG 运行上下文
- 保存最终问答结果

类型：

- DTO / Context Object

---

### com.ai.rag.refactor.trace

主要类：

- RagStep
- RagTraceEvent
- RagTraceHook
- RagTraceSink
- StepExecutor
- TracingEmbeddingService
- TracingVectorStore
- TracingPromptService
- TracingLlmService
- TraceRepository 相关类
- TraceReplayService
- TraceQueryService
- TraceMetricsService

职责：

- RAG 运行过程可观测
- 记录输入、输出、耗时、异常
- 支持回放、查询、指标统计

设计模式 / 思想：

- Decorator
- Hook / Interceptor
- Repository
- Sink

注意：

Trace 是旁路系统，不是 RAG 主链路。当前阶段不继续深入扩展。

---

### com.ai.rag.refactor.golden

主要类：

- GoldenQuery
- GoldenQueryResult
- GoldenQueryEvaluator

职责：

- 固定问题集回归测试
- 验证检索结果是否命中预期关键词

类型：

- Regression Test / Golden Set

---

## 5. demo 包说明

### com.ai.rag.refactor.demo

该包下是课程阶段使用的 main 方法测试类。

它们不是正式生产代码。

后续将分为两类处理：

1. 保留少量教学 demo
2. 其余迁移到 src/test/java 或归档说明

---

## 6. 当前包结构问题

当前存在一个阶段性问题：

- com.ai.rag.refactor 包名偏教学过程
- demo 类较多
- 部分旧测试类可能已经不再是主入口
- Trace 子系统代码较多，需要边界说明

当前处理策略：

- 暂不大规模重命名
- 先归档 demo
- 保持 Spring Boot 主链路稳定
- 后续再考虑 refactor → application / core

---

## 7. 当前主链路

问答链路：

```text
HTTP Client
   ↓
RagController
   ↓
RagFacade
   ↓
RagPipeline
   ↓
Retriever
   ↓
PromptService
   ↓
LlmService
   ↓
RagAskResponse
````

入库链路：

```text
HTTP Client
   ↓
IngestionController
   ↓
IngestionPipeline
   ↓
DocumentLoader
   ↓
ChunkStrategy
   ↓
EmbeddingService
   ↓
VectorStore
   ↓
IngestionLoadResponse
```

---

## 8. 当前结论

当前项目已经从 main 方法 RAG demo，演进为 Spring Boot RAG 服务雏形。

后续整理重点：

1. 归档 demo 类
2. 清理旧入口
3. 完善 README
4. 补充启动检查清单
5. 保持主链路清晰
   EOF

````

---

# 5. 检查文档是否创建成功

执行：

```bash
head -40 docs/package-structure.md
````

如果能看到：

```text
# Java RAG 项目包结构说明
```

就说明文档创建成功。

---

# 6. 本课验收标准

这三点成立即可：

```text
1. docs/package-structure.md 已创建
2. 文档中能区分 Spring Boot 工程层 / Adapter 层 / RAG 应用内核层
3. 明确 demo 包是教学测试代码，不是正式生产入口
```

---

# 7. 本课结论

今天我们没有移动代码，是正确的。

因为项目整理顺序应该是：

```text
先看清结构
再归档 demo
再写 README
最后才考虑包名重构
```

下一课进入：

# W3 - Lesson 10：Demo / Test 类归档

这节会处理：

```text
哪些 demo 类保留
哪些 demo 类可以迁移
哪些旧测试类不再作为主入口
```

