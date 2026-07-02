进入 **W2 - Lesson 15：`pattern-map.md` 模式标注**

这一课不写 Java 业务代码，只做一件事：

> 把当前 Java RAG 工程里已经落地的设计模式，统一标注成一份架构说明文档。

这一步非常重要，因为它把“我写了很多类”收敛成：

```text
这些类分别承担什么架构职责？
这些职责对应哪些设计模式？
以后系统为什么好扩展？
```

---

# 1. 创建文档目录

在项目根目录执行：

```bash
cd /data/projects/ai-rag-system
mkdir -p docs
nano docs/pattern-map.md
```

---

# 2. 写入 `pattern-map.md`

把下面内容完整粘进去。

````md
# Java RAG 系统设计模式标注图

## 1. 当前系统定位

本项目是一个 Java 版 RAG 最小工程系统，已经完成：

- 文档入库链路：Document → Chunk → Embedding → VectorStore
- 问答链路：Question → Retriever → Prompt → LLM → Answer
- 可观测链路：TraceEvent → TraceSink → TraceRepository → Replay / Query / Metrics

当前系统不是简单 Demo，而是一个具备可扩展结构的 RAG 工程雏形。

---

## 2. 总体架构图

```text
TestRagFacade
   ↓
RagBuilder
   ↓
RagFacade
   ↓
RagPipeline
   ↓
Retriever
   ↓
CacheRetriever
   ↓
VectorStoreRetriever
   ↓
EmbeddingService + VectorStore
   ↓
OllamaEmbeddingService + MilvusVectorStore

PromptService
   ↓
PromptBuilder

LlmService
   ↓
OllamaLlmService
````

入库链路：

```text
TestIngestionPipeline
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
```

Trace 链路：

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

---

## 3. Adapter 模式

### 3.1 EmbeddingService / OllamaEmbeddingService

```text
EmbeddingService
   ↓
OllamaEmbeddingService
```

`EmbeddingService` 是端口，表示“文本向量化能力”。

`OllamaEmbeddingService` 是适配器，负责调用 Ollama 的 embedding API。

好处：

* 业务代码不依赖 Ollama 细节
* 后续可以替换成本地服务、OpenAI embedding、vLLM embedding
* RAG Pipeline 不需要改

---

### 3.2 VectorStore / MilvusVectorStore

```text
VectorStore
   ↓
MilvusVectorStore
```

`VectorStore` 是向量存储接口。

`MilvusVectorStore` 是 Milvus 的适配器。

好处：

* RAG 主流程不依赖 Milvus SDK
* 后续可以替换为 Chroma、PGVector、Elasticsearch Vector、Qdrant
* 检索实现变化不会污染 RagPipeline

---

### 3.3 LlmService / OllamaLlmService

```text
LlmService
   ↓
OllamaLlmService
```

`LlmService` 是生成模型接口。

`OllamaLlmService` 是 Ollama generate API 的适配器。

好处：

* 后续可以切换 OpenAI、Claude、Gemini、本地 vLLM
* Prompt 构造和模型调用解耦
* LLM 调用失败可以独立治理

---

## 4. Strategy 模式

### ChunkStrategy

```text
ChunkStrategy
   ├── FixedSizeChunkStrategy
   └── MarkdownChunkStrategy
```

`ChunkStrategy` 表示“如何切分文档”。

不同策略：

* `FixedSizeChunkStrategy`：固定长度切分
* `MarkdownChunkStrategy`：尽量保留 Markdown 标题和段落结构

好处：

* IngestionPipeline 不关心具体切分算法
* 更换 chunk 策略不需要修改入库主流程
* 后续可以扩展 RecursiveChunkStrategy、TokenAwareChunkStrategy、SemanticChunkStrategy

---

## 5. Facade 模式

### RagFacade

```text
外部调用者
   ↓
RagFacade.ask(question)
   ↓
RagPipeline
```

`RagFacade` 是系统统一入口。

它对外暴露：

```java
ask(question)
answer(question)
```

好处：

* 外部调用者不需要知道 Embedding、Retriever、Prompt、LLM 的细节
* 隐藏 RAG 内部复杂流程
* 后续接 Spring Controller 时，只需要调用 RagFacade

---

## 6. Builder 模式

### RagBuilder

```text
RagConfig
   ↓
RagBuilder
   ↓
RagFacade
```

`RagBuilder` 负责组装完整系统。

它创建并连接：

* OllamaEmbeddingService
* MilvusVectorStore
* VectorStoreRetriever
* CacheRetriever
* PromptBuilder
* OllamaLlmService
* RagPipeline
* RagFacade
* Trace 相关组件

好处：

* 测试类不需要手动 new 一堆对象
* 组装逻辑集中管理
* 后续接 Spring Boot Bean 或 application.yml 更容易

---

## 7. Pipeline 模式

### RagPipeline

```text
Retriever
   ↓
PromptService
   ↓
LlmService
   ↓
RagResponse
```

`RagPipeline` 表示问答主流程。

它负责：

* 检索上下文
* 构造 Prompt
* 调用 LLM
* 构造 RagResponse

好处：

* RAG 问答过程显式化
* 每一步可以单独替换
* 便于加入 Trace、Cache、Rerank、Guardrail

---

### IngestionPipeline

```text
DocumentLoader
   ↓
ChunkStrategy
   ↓
EmbeddingService
   ↓
VectorStore.insert()
```

`IngestionPipeline` 表示文档入库主流程。

它负责：

* 读取文档
* 切分 chunk
* 生成 embedding
* 写入向量库

好处：

* 入库链路和问答链路分离
* 文档处理可以独立优化
* 企业级 RAG 必须区分 ingestion 和 query

---

## 8. Decorator 模式

### CacheRetriever

```text
Retriever
   ↓
CacheRetriever
   ↓
VectorStoreRetriever
```

`CacheRetriever` 包装另一个 Retriever。

它增强了缓存能力：

* 第一次查询：MISS，继续调用真实 Retriever
* 第二次相同查询：HIT，直接返回缓存结果

好处：

* 不修改 VectorStoreRetriever
* 不修改 RagPipeline
* 通过包装增强能力

---

### Tracing Decorator

```text
TracingEmbeddingService
   ↓
OllamaEmbeddingService

TracingVectorStore
   ↓
MilvusVectorStore

TracingPromptService
   ↓
PromptBuilder

TracingLlmService
   ↓
OllamaLlmService
```

这些类负责给原始组件增加 Trace 能力。

好处：

* 原始组件不写日志
* Trace 逻辑不污染业务逻辑
* 组件能力可以非侵入增强

---

## 9. Repository 模式

### TraceRepository

```text
TraceRepository
   ↓
InMemoryTraceRepository
```

`TraceRepository` 抽象 Trace 存储能力。

`InMemoryTraceRepository` 是内存实现。

好处：

* Trace 存储位置可替换
* 后续可以扩展 FileTraceRepository、DatabaseTraceRepository、RedisTraceRepository
* TraceReplayService、TraceQueryService、TraceMetricsService 不依赖具体存储

---

## 10. Hook / Interceptor 思想

### StepExecutor + RagTraceHook

```text
StepExecutor
   ↓
RagTraceHook
   ↓
RagTraceEvent
```

`StepExecutor` 在步骤执行前后触发事件：

* START
* SUCCESS
* ERROR

`RagTraceHook` 接收事件。

好处：

* 统一记录输入、输出、耗时、异常
* 为 Debug、Replay、Metrics 提供基础数据
* 类似简化版 LangSmith / OpenTelemetry 思想

---

## 11. DTO / Context Object

### RagContext

```text
traceId
question
contexts
prompt
```

`RagContext` 保存一次 RAG 运行过程中的上下文快照。

### RagResponse

```text
RagContext
answer
```

`RagResponse` 是一次问答的完整返回结果。

好处：

* 不只返回 String
* 保留检索上下文和 Prompt
* 后续方便做 Trace、Debug、引用来源、质量评估

---

## 12. Golden Query 回归测试

### GoldenQuery / GoldenQueryEvaluator

```text
固定问题
   ↓
RagFacade.ask()
   ↓
检查 contexts 是否命中关键词
   ↓
PASS / FAIL
```

它不是设计模式，但它是 RAG 工程化能力。

作用：

* 检查检索质量是否退化
* 验证 ChunkStrategy、Embedding、topK、缓存等改动是否影响结果
* 从“主观感觉好不好”变成“可重复验证”

---

## 13. 当前系统已经落地的模式清单

| 模式 / 思想              | 对应类                                                                                                      |
| -------------------- | -------------------------------------------------------------------------------------------------------- |
| Adapter              | OllamaEmbeddingService / MilvusVectorStore / OllamaLlmService                                            |
| Strategy             | ChunkStrategy / FixedSizeChunkStrategy / MarkdownChunkStrategy                                           |
| Facade               | RagFacade                                                                                                |
| Builder              | RagBuilder / RagConfig                                                                                   |
| Pipeline             | RagPipeline / IngestionPipeline                                                                          |
| Decorator            | CacheRetriever / TracingEmbeddingService / TracingVectorStore / TracingPromptService / TracingLlmService |
| Repository           | TraceRepository / InMemoryTraceRepository                                                                |
| Hook / Interceptor   | StepExecutor / RagTraceHook                                                                              |
| DTO / Context Object | RagContext / RagResponse                                                                                 |
| Regression Test      | GoldenQueryEvaluator                                                                                     |

---

## 14. 当前架构边界

主业务系统：

```text
IngestionPipeline
RagPipeline
RagFacade
```

外部系统适配：

```text
OllamaEmbeddingService
OllamaLlmService
MilvusVectorStore
```

增强能力：

```text
CacheRetriever
TracingXXX
TraceRepository
GoldenQueryEvaluator
```

当前重点：

* RAG 主链路保持清晰
* Trace 作为旁路系统，不继续无限扩展
* 后续进入 Spring Boot API 和配置外置化

---

## 15. 下一阶段方向

后续优先级：

```text
1. 配置外置化 application.yml
2. Spring Boot Controller
3. API 层返回 RagResponse
4. 入库 API
5. Error Handling
6. 简单工程化总结
```

不要继续深挖 Trace，避免偏离主线。

````

---

# 3. 保存后检查文件

执行：

```bash
cat docs/pattern-map.md | head -40
````

确认能看到文档开头。

---

# 4. 本课验收标准

这三点成立就通过：

```text
1. docs/pattern-map.md 存在
2. 文档中标注了 Adapter / Strategy / Facade / Builder / Pipeline / Decorator / Repository
3. 每个模式都能对应到当前 Java 工程里的具体类
```

---

# 5. 这一课的意义

这一课不是写文档这么简单。

你现在完成的是：

```text
代码结构 → 架构认知 → 设计模式映射
```

这才是这门课真正的目标。

如果只会写代码，你看到的是：

```text
一堆类
```

现在你看到的是：

```text
每个类在系统里为什么存在
它隔离了什么变化
它对应什么设计模式
它未来怎么扩展
```

---

# 6. W2 当前状态

到这里，W2 可以正式收尾。

你完成了：

```text
Decorator：CacheRetriever / TracingXXX
Strategy：ChunkStrategy
Pipeline：IngestionPipeline
Trace：Hook / Sink / Repository / Replay / Query / Metrics
Golden Query：回归测试雏形
pattern-map.md：模式标注文档
```

下一阶段建议进入：

```text
W3 - Lesson 1：配置外置化 application.yml
```

也就是把当前 `RagConfig.defaultConfig()` 里的配置迁移到 Spring Boot 配置体系里。

