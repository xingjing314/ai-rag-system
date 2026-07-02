进入 **W2 - Lesson 10：Trace 子系统收敛总结**。

这节课**不写新代码**。目标只有一个：

> 把我们已经写出来的 Trace 子系统收敛成清晰架构，明确它的边界，然后停止继续深入 Trace，回到 RAG 主线。

---

# 1. 为什么要收敛 Trace？

我们已经做了很多 Trace 能力：

```text
RagTraceHook
StepExecutor
RagTraceSink
ConsoleRagTraceSink
RepositoryTraceSink
TraceRepository
InMemoryTraceRepository
TraceReplayService
TraceQueryService
TraceMetricsService
TracingEmbeddingService
TracingVectorStore
TracingPromptService
TracingLlmService
```

这已经不是简单日志了，而是一个小型 **AI 系统可观测子系统**。

它已经具备：

```text
记录事件
输出事件
保存事件
回放事件
查询事件
统计指标
```

所以现在继续深入，会偏离我们原始课程目标。

原始主线是：

> 通过 Java RAG 项目理解设计模式和 AI 系统架构，而不是专门做一个 Trace 平台。

---

# 2. 当前 Trace 子系统总架构

现在你的 Trace 架构可以这样理解：

```text
RagPipeline
   │
   ├── QUESTION_RECEIVED
   └── ANSWER_OUTPUT

TracingEmbeddingService
   └── QUESTION_EMBEDDING

TracingVectorStore
   └── VECTOR_SEARCH

TracingPromptService
   └── PROMPT_BUILD

TracingLlmService
   └── LLM_GENERATE

          ↓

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

          ↓

TraceReplayService
TraceQueryService
TraceMetricsService
```

这张图的关键是：

```text
业务流程产生步骤事件
StepExecutor 统一包装执行
Hook 负责接收事件
Sink 负责输出事件
Repository 负责保存事件
Replay / Query / Metrics 负责使用事件
```

---

# 3. 每一层的职责

## 3.1 `RagStep`

它定义 RAG 过程中有哪些关键步骤：

```text
QUESTION_RECEIVED
QUESTION_EMBEDDING
VECTOR_SEARCH
PROMPT_BUILD
LLM_GENERATE
ANSWER_OUTPUT
```

它回答的是：

> 系统要观察哪些步骤？

---

## 3.2 `RagTracePhase`

它定义每个步骤的生命周期：

```text
START
SUCCESS
ERROR
```

它回答的是：

> 每个步骤现在处于什么阶段？

---

## 3.3 `RagTraceEvent`

它是一次 Trace 事件的数据结构。

里面包含：

```text
traceId
step
phase
inputSummary
outputSummary
costMs
errorMessage
```

它回答的是：

> 某一步发生了什么？

---

## 3.4 `StepExecutor`

这是 Trace 子系统的核心执行器。

它做三件事：

```text
执行前发 START 事件
执行成功发 SUCCESS 事件
执行失败发 ERROR 事件
```

它的本质是：

> 在业务方法外面包一层执行边界。

例如：

```java
stepExecutor.execute(
    traceContext,
    RagStep.LLM_GENERATE,
    prompt,
    () -> llmService.generate(prompt)
);
```

这就是 Java 里“钩子机制”的具体落地。

---

## 3.5 `RagTraceHook`

它是钩子接口。

```java
void onStart(RagTraceEvent event);
void onSuccess(RagTraceEvent event);
void onError(RagTraceEvent event);
```

它不关心事件怎么保存，也不关心事件怎么展示。

它只定义：

> Trace 事件发生后，外部可以接入什么动作。

---

## 3.6 `RagTraceSink`

它是 Trace 输出接口。

```java
void write(RagTraceEvent event);
```

它的意义是：

> 把事件写到哪里，由 Sink 决定。

现在有：

```text
ConsoleRagTraceSink      写到控制台
RepositoryTraceSink      写到 Repository
```

未来可以扩展：

```text
FileTraceSink
DatabaseTraceSink
OpenTelemetryTraceSink
```

---

## 3.7 `TraceRepository`

它是 Trace 存储接口。

现在有：

```text
InMemoryTraceRepository
```

它负责：

```text
save(event)
findAll()
findByTraceId(traceId)
clear()
```

它回答的是：

> Trace 事件如何保存和查询？

---

## 3.8 `TraceReplayService`

它负责回放一次 RAG 的执行过程。

它回答的是：

> 这次 RAG 是如何一步一步运行的？

---

## 3.9 `TraceQueryService`

它负责筛选 Trace 事件。

比如：

```text
只看 LLM_GENERATE
只看 ERROR
只看慢事件
统计成功事件总耗时
```

它回答的是：

> 我想从这批事件里查什么？

---

## 3.10 `TraceMetricsService`

它负责把 Trace 事件变成指标。

比如：

```text
总耗时
最慢步骤
每一步耗时
```

它回答的是：

> 这次 RAG 性能表现如何？

---

# 4. 这部分真正学到的设计模式

这部分不是单一设计模式，而是多个模式组合。

## Decorator

这一组是最典型的 Decorator：

```text
TracingEmbeddingService  包装 OllamaEmbeddingService
TracingVectorStore       包装 MilvusVectorStore
TracingPromptService     包装 PromptBuilder
TracingLlmService        包装 OllamaLlmService
```

核心思想：

> 不改原对象，在外面包一层增强能力。

---

## Hook / Interceptor

`StepExecutor + RagTraceHook` 是 Hook / Interceptor 思想。

核心思想：

> 在方法执行前、成功后、失败后，统一插入横切逻辑。

---

## Repository

`TraceRepository + InMemoryTraceRepository` 是 Repository 思想。

核心思想：

> 存储能力抽象出来，未来可以替换内存、文件、数据库。

---

## Adapter

`RepositoryTraceSink` 也是一个小型 Adapter。

它把：

```text
RagTraceSink.write(event)
```

适配到：

```text
TraceRepository.save(event)
```

---

## Strategy 的影子

多个 Sink 可以切换：

```text
ConsoleRagTraceSink
RepositoryTraceSink
未来 FileTraceSink
```

这也有 Strategy 的味道：

> 同一个输出接口，不同输出策略。

---

# 5. Trace 子系统的边界

现在必须明确：Trace 不是 RAG 主链路。

RAG 主链路是：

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

Trace 是旁路系统：

```text
观察主链路
记录主链路
分析主链路
```

也就是说：

```text
RAG 是主业务
Trace 是可观测辅助系统
```

这个边界非常重要。

不能让 Trace 反过来主导课程。

---

# 6. 当前 Trace 子系统的价值

这部分虽然已经有点深入，但它给你建立了非常关键的工程理解：

```text
日志不是 Trace
Trace 不是字符串
Trace 是结构化运行事件
运行事件可以存储
运行事件可以回放
运行事件可以查询
运行事件可以统计
```

这就是企业级 AI 系统里可观测性的核心。

以后你看到 LangSmith、OpenTelemetry、Agent Trace、Workflow Debugger，就不会觉得神秘。

它们本质上都是：

```text
运行步骤
事件记录
时间线
输入输出
耗时
异常
回放
分析
```

---

# 7. 当前不要继续深入的内容

现在不要继续做：

```text
TraceReportService
FileTraceSink
DatabaseTraceSink
OpenTelemetryTraceSink
Trace UI
Trace Dashboard
Token Cost 分析
链路采样
分布式 Trace
```

这些都很有价值，但它们属于后续“企业级可观测专题”。

现在继续做，会偏离 RAG 架构主线。

---

# 8. 当前代码可以保留，但不再扩展

Trace 子系统目前可以保留为：

```text
RAG 工程增强能力
```

后续如果用到，我们就用它；但暂时不继续扩展它。

也就是说：

```text
Trace 子系统：封存
RAG 主系统：继续推进
```

---

# 9. 下一阶段回到 RAG 主线

接下来我们要回到原始课程主线：

```text
W2 - Lesson 11：ChunkStrategy（Strategy 模式）
W2 - Lesson 12：IngestionPipeline（入库流水线）
W2 - Lesson 13：CacheRetriever（Decorator 回到检索增强）
W2 - Lesson 14：Golden Query 测试雏形
W2 - Lesson 15：pattern-map.md 模式标注
```

这才更贴近我们最初的目标：

> 用 Java 真实工程，把 Python 设计模式课程重新走一遍，并且理解 AI 系统架构。

---

# 10. 本课最终结论

Trace 这部分到这里为止，结论是：

```text
我们已经完成了一个最小可观测子系统。
它证明了 Decorator / Hook / Sink / Repository / Replay / Metrics 的架构价值。
但它不是当前阶段主线，后续暂时停止扩展。
```

一句话总结：

> Trace 不是目的，Trace 是让 RAG 系统可解释、可调试、可观测的工程支撑。现在支撑已经够用，应该回到 RAG 主体结构。

