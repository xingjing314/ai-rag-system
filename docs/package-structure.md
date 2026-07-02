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