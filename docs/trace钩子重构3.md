进入 **W2 - Lesson 5：MemoryTraceSink**。

这一课只做一件事：

> 把 Trace 事件不仅打印到控制台，还保存到内存里，让一次 RAG 运行可以被“回放”和“检查”。

这一步是后面做：

```text
Debug 页面
Trace 回放
Checkpoint
运行审计
错误定位
```

的基础。

---

# 1. 当前结构问题

上一课之后，你的 Trace 链路是：

```text
StepExecutor
   ↓
SinkRagTraceHook
   ↓
RagTraceSink
   ↓
ConsoleRagTraceSink
```

现在的问题是：

```text
Trace 只打印出来
打印完就没了
```

这不够。企业级系统里，Trace 不能只是日志，它还应该能被保存、查询、回放。

所以本课新增：

```text
MemoryTraceSink
```

结构变成：

```text
StepExecutor
   ↓
SinkRagTraceHook
   ↓
RagTraceSink
      ├── ConsoleRagTraceSink
      └── MemoryTraceSink
```

---

# 2. 先升级 RagContext：保存 traceId

现在 `RagResponse` 里能看到：

```text
question
contexts
prompt
answer
```

但还看不到：

```text
traceId
```

这不合理。因为如果我们把 Trace 存到内存里，调用者必须知道本次请求对应哪个 traceId。

打开：

```text
src/main/java/com/ai/rag/refactor/model/RagContext.java
```

改成：

```java
package com.ai.rag.refactor.model;

import java.util.List;

public record RagContext(
        String traceId,
        String question,
        List<String> contexts,
        String prompt
) {
}
```

严格解释：

```text
RagContext = 一次 RAG 运行的上下文快照
traceId = 这次运行的唯一编号
```

---

# 3. 修改 RagPipeline：构造 RagContext 时写入 traceId

打开：

```text
src/main/java/com/ai/rag/refactor/pipeline/RagPipeline.java
```

找到这段：

```java
RagContext ragContext = new RagContext(
        tracedQuestion,
        contexts,
        prompt
);
```

改成：

```java
RagContext ragContext = new RagContext(
        traceContext.traceId(),
        tracedQuestion,
        contexts,
        prompt
);
```

这一步非常重要。

现在：

```text
RagResponse.context().traceId()
```

就能拿到本次 RAG 运行的 traceId。

---

# 4. 创建 MemoryTraceSink

新建文件：

```text
src/main/java/com/ai/rag/refactor/trace/MemoryTraceSink.java
```

代码：

```java
package com.ai.rag.refactor.trace;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MemoryTraceSink implements RagTraceSink {

    private final List<RagTraceEvent> events =
            Collections.synchronizedList(new ArrayList<>());

    @Override
    public void write(RagTraceEvent event) {
        events.add(event);
    }

    public List<RagTraceEvent> getAllEvents() {
        synchronized (events) {
            return new ArrayList<>(events);
        }
    }

    public List<RagTraceEvent> getEventsByTraceId(String traceId) {
        synchronized (events) {
            return events.stream()
                    .filter(event -> event.traceId().equals(traceId))
                    .toList();
        }
    }

    public void clear() {
        events.clear();
    }
}
```

这里有三个关键点：

```text
write()              保存 Trace 事件
getAllEvents()       查看全部事件
getEventsByTraceId() 查看某一次请求的事件
```

为什么不用普通 `ArrayList`？

因为后面 Spring Boot API 进来后，可能多个请求同时执行。这里先用：

```java
Collections.synchronizedList(...)
```

做一个最小线程安全保护。

---

# 5. 修改 RagBuilder：允许外部传入 TraceSink

现在 `RagBuilder` 里大概率是这样：

```java
StepExecutor stepExecutor = new StepExecutor(
        List.of(
                new SinkRagTraceHook(
                        List.of(new ConsoleRagTraceSink())
                )
        )
);
```

这有问题：

```text
TraceSink 写死在 Builder 里
外部没法加 MemoryTraceSink
```

所以要让 `RagBuilder` 支持传入 sink。

打开：

```text
src/main/java/com/ai/rag/refactor/builder/RagBuilder.java
```

把完整代码调整成下面这个版本：

```java
package com.ai.rag.refactor.builder;

import com.ai.rag.embedding.EmbeddingService;
import com.ai.rag.embedding.OllamaEmbeddingService;
import com.ai.rag.llm.LlmService;
import com.ai.rag.llm.OllamaLlmService;
import com.ai.rag.prompt.PromptBuilder;
import com.ai.rag.prompt.PromptService;
import com.ai.rag.refactor.config.RagConfig;
import com.ai.rag.refactor.facade.RagFacade;
import com.ai.rag.refactor.pipeline.RagPipeline;
import com.ai.rag.refactor.retriever.Retriever;
import com.ai.rag.refactor.retriever.VectorStoreRetriever;
import com.ai.rag.refactor.trace.ConsoleRagTraceSink;
import com.ai.rag.refactor.trace.RagTraceSink;
import com.ai.rag.refactor.trace.SinkRagTraceHook;
import com.ai.rag.refactor.trace.StepExecutor;
import com.ai.rag.refactor.trace.TracingEmbeddingService;
import com.ai.rag.refactor.trace.TracingLlmService;
import com.ai.rag.refactor.trace.TracingPromptService;
import com.ai.rag.refactor.trace.TracingVectorStore;
import com.ai.rag.vector.MilvusVectorStore;
import com.ai.rag.vector.VectorStore;

import java.util.ArrayList;
import java.util.List;

public class RagBuilder {

    private RagConfig config = RagConfig.defaultConfig();

    private final List<RagTraceSink> traceSinks = new ArrayList<>();

    public RagBuilder() {
        this.traceSinks.add(new ConsoleRagTraceSink());
    }

    public RagBuilder withConfig(RagConfig config) {
        this.config = config;
        return this;
    }

    public RagBuilder withTraceSink(RagTraceSink sink) {
        this.traceSinks.add(sink);
        return this;
    }

    public RagBuilder withTraceSinks(List<RagTraceSink> sinks) {
        this.traceSinks.addAll(sinks);
        return this;
    }

    public RagFacade build() {

        StepExecutor stepExecutor = new StepExecutor(
                List.of(
                        new SinkRagTraceHook(traceSinks)
                )
        );

        EmbeddingService rawEmbeddingService = new OllamaEmbeddingService(
                config.embeddingEndpoint(),
                config.embeddingModel()
        );

        EmbeddingService embeddingService = new TracingEmbeddingService(
                rawEmbeddingService,
                stepExecutor
        );

        VectorStore rawVectorStore = new MilvusVectorStore();

        VectorStore vectorStore = new TracingVectorStore(
                rawVectorStore,
                stepExecutor
        );

        Retriever retriever = new VectorStoreRetriever(
                embeddingService,
                vectorStore,
                config.topK()
        );

        PromptService rawPromptService = new PromptBuilder();

        PromptService promptService = new TracingPromptService(
                rawPromptService,
                stepExecutor
        );

        LlmService rawLlmService = new OllamaLlmService(
                config.llmEndpoint(),
                config.llmModel()
        );

        LlmService llmService = new TracingLlmService(
                rawLlmService,
                stepExecutor
        );

        RagPipeline pipeline = new RagPipeline(
                retriever,
                promptService,
                llmService,
                stepExecutor
        );

        return new RagFacade(pipeline);
    }
}
```

这一版的关键变化是：

```java
private final List<RagTraceSink> traceSinks = new ArrayList<>();
```

和：

```java
public RagBuilder withTraceSink(RagTraceSink sink)
```

现在 Builder 不再只支持 Console，也可以插入 Memory。

---

# 6. 修改 TestRagFacade：接入 MemoryTraceSink

打开：

```text
src/main/java/com/ai/rag/refactor/demo/TestRagFacade.java
```

改成：

```java
package com.ai.rag.refactor.demo;

import com.ai.rag.refactor.builder.RagBuilder;
import com.ai.rag.refactor.facade.RagFacade;
import com.ai.rag.refactor.model.RagResponse;
import com.ai.rag.refactor.trace.MemoryTraceSink;
import com.ai.rag.refactor.trace.RagTraceEvent;

import java.util.List;

public class TestRagFacade {

    public static void main(String[] args) {

        String question = "什么是信息化？";

        MemoryTraceSink memoryTraceSink = new MemoryTraceSink();

        RagFacade ragFacade = new RagBuilder()
                .withTraceSink(memoryTraceSink)
                .build();

        RagResponse response = ragFacade.ask(question);

        System.out.println("\n========== RAG RESPONSE ==========");

        System.out.println("TRACE ID:");
        System.out.println(response.context().traceId());

        System.out.println("\nQUESTION:");
        System.out.println(response.context().question());

        System.out.println("\nCONTEXTS:");
        for (int i = 0; i < response.context().contexts().size(); i++) {
            System.out.println("---- context " + (i + 1) + " ----");
            System.out.println(response.context().contexts().get(i));
        }

        System.out.println("\nPROMPT:");
        System.out.println(response.context().prompt());

        System.out.println("\nANSWER:");
        System.out.println(response.answer());

        System.out.println("\n========== MEMORY TRACE EVENTS ==========");

        List<RagTraceEvent> events =
                memoryTraceSink.getEventsByTraceId(response.context().traceId());

        for (RagTraceEvent event : events) {
            System.out.println(
                    event.phase()
                            + " | "
                            + event.step()
                            + " | cost="
                            + event.costMs()
                            + "ms"
            );
        }
    }
}
```

---

# 7. 运行

```bash
mvn clean compile
```

然后：

```bash
mvn exec:java -Dexec.mainClass="com.ai.rag.refactor.demo.TestRagFacade"
```

---

# 8. 预期输出

你应该看到两类输出。

第一类：控制台 Trace：

```text
[TRACE START]
traceId = xxx
step    = QUESTION_RECEIVED
...
```

第二类：内存 Trace 回放：

```text
========== MEMORY TRACE EVENTS ==========
START | QUESTION_RECEIVED | cost=0ms
SUCCESS | QUESTION_RECEIVED | cost=1ms
START | QUESTION_EMBEDDING | cost=0ms
SUCCESS | QUESTION_EMBEDDING | cost=xxxms
START | VECTOR_SEARCH | cost=0ms
SUCCESS | VECTOR_SEARCH | cost=xxxms
START | PROMPT_BUILD | cost=0ms
SUCCESS | PROMPT_BUILD | cost=xxxms
START | LLM_GENERATE | cost=0ms
SUCCESS | LLM_GENERATE | cost=xxxms
START | ANSWER_OUTPUT | cost=0ms
SUCCESS | ANSWER_OUTPUT | cost=xxxms
```

---

# 9. 本课验收标准

这五点成立就通过：

```text
1. MemoryTraceSink 存在
2. MemoryTraceSink 能保存 RagTraceEvent
3. RagContext 中包含 traceId
4. TestRagFacade 能通过 traceId 查到本次请求的事件
5. ConsoleTrace 和 MemoryTrace 同时工作
```

---

# 10. 架构意义

上一课你的系统是：

```text
事件产生 → 控制台输出
```

这一课变成：

```text
事件产生
   ↓
SinkRagTraceHook
   ↓
多个 Sink
      ├── ConsoleRagTraceSink
      └── MemoryTraceSink
```

这一步非常关键。

因为你现在已经把 Trace 系统变成了：

```text
可插拔输出体系
```

这就为后面铺路：

```text
FileTraceSink
DatabaseTraceSink
OpenTelemetryTraceSink
TraceReplay
Checkpoint
```

---

# 11. 严格架构判断

`MemoryTraceSink` 不是最终生产方案。

它的问题是：

```text
进程重启就丢
内存可能无限增长
多用户场景需要清理策略
```

但它非常适合教学阶段，因为它让你第一次看到：

```text
Trace 不是日志
Trace 是可被系统读取的运行数据
```

下一课建议进入：

```text
W2 - Lesson 6：TraceRepository
```

把 `MemoryTraceSink` 再往前抽一层，让 Trace 存储从 Sink 中拆出来。

