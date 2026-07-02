进入 **W3 - Lesson 13：W1-W3 总结：Java RAG 工程版最终架构图**

这一课不写新代码。
目标只有一个：

> 把 W1、W2、W3 已经完成的 Java RAG 工程，收敛成一张最终架构图，并明确每一层为什么存在。

---

# 1. 当前阶段总定位

我们现在已经完成了三个阶段。

## W1：Java RAG 最小闭环

W1 解决的问题是：

```text
Java 版 RAG 能不能真实跑通？
```

完成链路：

```text
Markdown 文档
   ↓
Chunk
   ↓
Embedding
   ↓
Milvus
   ↓
Question
   ↓
Vector Search
   ↓
Prompt
   ↓
LLM
   ↓
Answer
```

W1 的核心成果是：

```text
真实 Embedding
真实 Milvus
真实 LLM
真实 RAG 问答闭环
```

不是 mock。

---

## W2：设计模式增强与可观测能力

W2 解决的问题是：

```text
RAG 系统能不能变得可扩展、可替换、可观测、可测试？
```

完成内容：

```text
ChunkStrategy
IngestionPipeline
CacheRetriever
Tracing Decorator
TraceRepository
TraceReplayService
TraceQueryService
TraceMetricsService
Golden Query
pattern-map.md
```

W2 的核心成果是：

```text
RAG 不再只是能跑，而是开始具备工程结构。
```

---

## W3：Spring Boot 工程化与项目收尾

W3 解决的问题是：

```text
这个 Java RAG 系统能不能作为后端服务被外部调用？
```

完成内容：

```text
application.yml
RagProperties
RagBeanConfig
RagController
IngestionController
API DTO
GlobalExceptionHandler
README.md
环境启动检查清单
项目包结构复盘
```

W3 的核心成果是：

```text
RAG 从 main 方法测试系统，升级为 Spring Boot HTTP 服务。
```

---

# 2. Java RAG 工程版最终总架构图

现在整个系统可以这样理解：

```text
                          ┌────────────────────────┐
                          │      HTTP Client       │
                          │   curl / 前端 / 外部系统 │
                          └───────────┬────────────┘
                                      │
                   ┌──────────────────┴──────────────────┐
                   │                                     │
                   ▼                                     ▼
        ┌─────────────────────┐              ┌────────────────────────┐
        │    RagController    │              │  IngestionController   │
        │   /api/rag/ask      │              │ /api/ingestion/load    │
        └──────────┬──────────┘              └───────────┬────────────┘
                   │                                     │
                   ▼                                     ▼
        ┌─────────────────────┐              ┌────────────────────────┐
        │    RagAskRequest    │              │ IngestionLoadRequest   │
        │    RagAskResponse   │              │ IngestionLoadResponse  │
        └──────────┬──────────┘              └───────────┬────────────┘
                   │                                     │
                   ▼                                     ▼
        ┌─────────────────────┐              ┌────────────────────────┐
        │      RagFacade      │              │   IngestionPipeline    │
        │    统一问答入口       │              │     文档入库流水线        │
        └──────────┬──────────┘              └───────────┬────────────┘
                   │                                     │
                   ▼                                     ▼
        ┌─────────────────────┐              ┌────────────────────────┐
        │     RagPipeline     │              │     DocumentLoader     │
        │    问答流程编排       │              │       文档读取           │
        └──────────┬──────────┘              └───────────┬────────────┘
                   │                                     │
                   ▼                                     ▼
        ┌─────────────────────┐              ┌────────────────────────┐
        │      Retriever      │              │     ChunkStrategy      │
        │      检索接口         │              │      文档切分策略         │
        └──────────┬──────────┘              └───────────┬────────────┘
                   │                                     │
                   ▼                                     ▼
        ┌─────────────────────┐              ┌────────────────────────┐
        │    CacheRetriever   │              │    EmbeddingService    │
        │     检索缓存增强      │              │       文本向量化接口       │
        └──────────┬──────────┘              └───────────┬────────────┘
                   │                                     │
                   ▼                                     ▼
        ┌─────────────────────┐              ┌────────────────────────┐
        │ VectorStoreRetriever│              │      VectorStore       │
        │  问题→向量→检索       │              │       向量存储接口        │
        └──────────┬──────────┘              └───────────┬────────────┘
                   │                                     │
                   ▼                                     ▼
        ┌─────────────────────┐              ┌────────────────────────┐
        │   EmbeddingService  │              │         Milvus         │
        │      bge-m3         │              │      向量数据库          │
        └──────────┬──────────┘              └────────────────────────┘
                   │
                   ▼
        ┌─────────────────────┐
        │     VectorStore     │
        │      Milvus检索      │
        └──────────┬──────────┘
                   │
                   ▼
        ┌─────────────────────┐
        │    PromptService    │
        │     Prompt构造       │
        └──────────┬──────────┘
                   │
                   ▼
        ┌─────────────────────┐
        │     LlmService      │
        │     gpt-oss:20b     │
        └──────────┬──────────┘
                   │
                   ▼
        ┌─────────────────────┐
        │    RagAskResponse   │
        │       最终答案        │
        └─────────────────────┘
```

---

# 3. 配置与装配架构图

现在系统不是靠测试类手动 `new` 对象，而是由 Spring Boot 统一装配。

```text
src/main/resources/application.yml
          ↓
RagProperties
          ↓
RagConfig
          ↓
RagBeanConfig
          ↓
┌────────────────────────────┐
│        Spring 容器          │
├────────────────────────────┤
│ RagFacade Bean             │
│ IngestionPipeline Bean     │
│ TraceRepository Bean       │
│ ChunkStrategy Bean         │
│ DocumentLoader Bean        │
│ EmbeddingService Bean      │
│ VectorStore Bean           │
└────────────────────────────┘
          ↓
Controller 注入使用
```

这条链路的意义是：

```text
配置来自 application.yml
对象由 Spring 创建
业务由 Facade / Pipeline 执行
Controller 不负责组装系统
```

---

# 4. 问答链路最终图

问答链路是当前系统的核心运行路径：

```text
POST /api/rag/ask
        ↓
RagController
        ↓
RagAskRequest
        ↓
RagFacade.ask(question)
        ↓
RagPipeline
        ↓
CacheRetriever
        ↓
VectorStoreRetriever
        ↓
TracingEmbeddingService
        ↓
OllamaEmbeddingService
        ↓
bge-m3 生成 question vector
        ↓
TracingVectorStore
        ↓
MilvusVectorStore.search()
        ↓
contexts
        ↓
TracingPromptService
        ↓
PromptBuilder
        ↓
prompt
        ↓
TracingLlmService
        ↓
OllamaLlmService
        ↓
gpt-oss:20b generate
        ↓
RagResponse
        ↓
RagAskResponse
        ↓
HTTP JSON
```

这里有几个关键点：

```text
CacheRetriever 只缓存检索结果，不缓存最终答案
TracingXXX 只负责观察，不污染原始业务组件
RagPipeline 只编排流程，不关心 Ollama / Milvus 细节
RagController 只处理 HTTP，不处理 RAG 内部流程
```

---

# 5. 入库链路最终图

入库链路和问答链路是并列的。

```text
POST /api/ingestion/load
        ↓
IngestionController
        ↓
IngestionLoadRequest
        ↓
IngestionPipeline.ingest(documentId, path)
        ↓
DocumentLoader.load(path)
        ↓
ChunkStrategy.split(text)
        ↓
EmbeddingService.embed(chunk)
        ↓
VectorStore.insert(chunkId, vector, text)
        ↓
Milvus
        ↓
IngestionResult
        ↓
IngestionLoadResponse
        ↓
HTTP JSON
```

这条链路的意义是：

```text
知识如何进入系统
```

问答链路的意义是：

```text
问题如何使用知识
```

企业级 RAG 一定要区分这两条链路。

---

# 6. Trace 旁路架构图

Trace 是旁路系统，不是主业务系统。

```text
RagPipeline / TracingXXX
        ↓
StepExecutor
        ↓
RagTraceEvent
        ↓
SinkRagTraceHook
        ↓
┌──────────────────────────────┐
│         RagTraceSink          │
├──────────────────────────────┤
│ ConsoleRagTraceSink           │
│ RepositoryTraceSink           │
└───────────────┬──────────────┘
                ↓
        TraceRepository
                ↓
        InMemoryTraceRepository
                ↓
┌──────────────────────────────┐
│ TraceReplayService            │
│ TraceQueryService             │
│ TraceMetricsService           │
└──────────────────────────────┘
```

Trace 子系统提供的是：

```text
记录
回放
查询
统计
```

它的边界必须明确：

```text
RAG 是主业务
Trace 是可观测辅助能力
```

---

# 7. 当前落地的设计模式总表

| 模式 / 思想            | 代表类                                                                           | 解决的问题           |
| ------------------ | ----------------------------------------------------------------------------- | --------------- |
| Adapter            | OllamaEmbeddingService / MilvusVectorStore / OllamaLlmService                 | 隔离外部系统调用细节      |
| Strategy           | ChunkStrategy / FixedSizeChunkStrategy / MarkdownChunkStrategy                | 切分算法可替换         |
| Facade             | RagFacade                                                                     | 对外隐藏 RAG 内部复杂流程 |
| Builder            | RagBuilder / RagConfig                                                        | 集中组装系统组件        |
| Pipeline           | RagPipeline / IngestionPipeline                                               | 显式表达业务流程        |
| Decorator          | CacheRetriever / TracingXXX                                                   | 不改原对象，增强能力      |
| Repository         | TraceRepository / InMemoryTraceRepository                                     | 抽象 Trace 存储     |
| Hook / Interceptor | StepExecutor / RagTraceHook                                                   | 在步骤边界挂载观察逻辑     |
| DTO                | RagAskRequest / RagAskResponse / IngestionLoadRequest / IngestionLoadResponse | 隔离 API 契约与内部模型  |
| Golden Query       | GoldenQueryEvaluator                                                          | 建立 RAG 检索回归测试雏形 |

---

# 8. W1-W3 的真实学习成果

你这三个阶段不是简单学了几个 Java 类。

你真正完成的是：

```text
从“能跑的 RAG”
升级到
“有工程结构的 Spring Boot RAG 服务”
```

更准确地说，你已经经历了四次升级。

---

## 第一次升级：从散乱测试到最小闭环

```text
TestMilvusInsert
TestMilvusSearch
TestRagAnswer
```

最初只是证明：

```text
Embedding 能跑
Milvus 能存
Milvus 能查
LLM 能生成
```

这是功能验证阶段。

---

## 第二次升级：从测试代码到架构内核

你提取了：

```text
RagFacade
RagPipeline
Retriever
RagResponse
RagBuilder
RagConfig
```

这一步让系统从：

```text
测试类编排流程
```

变成：

```text
系统内部有稳定结构
```

---

## 第三次升级：从能跑到可扩展

你加入了：

```text
ChunkStrategy
IngestionPipeline
CacheRetriever
Tracing Decorator
Golden Query
```

这一步让系统具备：

```text
策略可替换
能力可增强
流程可观测
质量可回归
```

---

## 第四次升级：从 main 方法到 HTTP 服务

你完成了：

```text
Spring Boot API
application.yml
Bean 装配
API DTO
统一异常处理
README
环境检查清单
```

这一步让系统从：

```text
本地教学代码
```

变成：

```text
可被外部调用的后端服务雏形
```

---

# 9. 当前项目边界

现在这个项目可以称为：

```text
Spring Boot Java RAG 工程雏形
```

它已经具备：

```text
文档入库
向量化
向量存储
语义检索
Prompt 构造
LLM 生成
HTTP API
配置外置化
异常处理
Trace
Golden Query
设计模式文档
```

但它还不是完整生产系统。

---

# 10. 尚未完成的生产级能力

后续如果继续工程化，可以补：

```text
文件上传
文档元数据表
幂等入库
文档删除 / 更新
用户隔离
权限认证
OpenAPI 文档
生产级缓存
持久化 Trace
Docker Compose 一键启动全部服务
JUnit / 集成测试自动化
CI/CD
Agent / Memory / Checkpoint / Workflow
```

这些不是当前阶段没做好，而是下一阶段的工作。

---

# 11. 当前最重要的架构认知

你现在应该牢牢记住这几个边界。

## Controller 不是业务核心

```text
Controller 只处理 HTTP
RagFacade 才是系统入口
RagPipeline 才是问答流程
```

---

## Adapter 隔离外部系统

```text
Ollama / Milvus 都不应该污染业务流程
```

业务层只依赖：

```text
EmbeddingService
VectorStore
LlmService
```

---

## Strategy 管变化算法

```text
ChunkStrategy 让切分方式可替换
```

以后换切分算法，不应该改 IngestionPipeline。

---

## Decorator 管增强能力

```text
CacheRetriever / TracingXXX
```

增强能力不应该侵入原始对象。

---

## Pipeline 表达业务流程

```text
RagPipeline = 问答流程
IngestionPipeline = 入库流程
```

这两条线必须分清。

---

## Repository 管存储抽象

```text
TraceRepository
```

以后从内存换成文件、数据库，不影响 Trace 使用方。

---

## DTO 稳定 API 契约

```text
内部模型可以变
外部 API 不要频繁变
```

---

# 12. W1-W3 最终验收清单

你可以用下面清单判断当前阶段是否完成：

```text
1. Milvus 能启动
2. Ollama 能调用
3. bge-m3 模型存在
4. gpt-oss:20b 模型存在
5. application.yml 能读取配置
6. Spring Boot 能启动
7. /api/rag/ask 返回 200
8. /api/ingestion/load 返回 200
9. 空 question 返回 400
10. 文件不存在返回 404
11. README.md 已完成
12. env-startup-checklist.md 已完成
13. pattern-map.md 已完成
14. package-structure.md 已完成
15. demo / test 类不污染 main 代码
```

如果这些都成立，W1-W3 可以认为阶段性完成。

---

# 13. 最终一句话总结

W1-W3 的最终成果是：

> 你用 Java 21 + Spring Boot + Ollama + Milvus，从零搭建了一个真实可运行的 RAG 系统，并通过 Adapter、Strategy、Facade、Builder、Pipeline、Decorator、Repository 等设计模式，把它收敛成了一个具备 API、配置、异常处理、可观测和回归测试雏形的 Spring Boot 工程。

这已经不是“学习 RAG API 怎么调”，而是：

```text
用真实 RAG 项目理解 AI 系统架构。
```

下一阶段再继续，就可以进入：

```text
Agent / Memory / Checkpoint / Workflow
```

但在进入之前，建议先让当前项目稳定保存一次 Git 提交。

