对，我们进入 **W2 - Lesson 3：Tracing Decorator 方案重构**。

这节课的核心不是“多写日志”，而是把上一课的 Trace 设计进一步纠正成：

```text
业务组件不写日志
Pipeline 不直接关心 embedding/vector/llm 的日志细节
Tracing 能力通过 Decorator 包在组件外面
```

也就是从：

```text
RagPipeline / VectorStoreRetriever 显式 StepExecutor
```

重构为：

```text
TracingEmbeddingService → OllamaEmbeddingService
TracingVectorStore      → MilvusVectorStore
TracingPromptService    → PromptBuilder
TracingLlmService       → OllamaLlmService
```

---

## 一、本课架构目标

重构后结构是：

```text
RagPipeline
   ↓
Retriever
   ↓
VectorStoreRetriever
   ↓
TracingEmbeddingService
   ↓
OllamaEmbeddingService

VectorStoreRetriever
   ↓
TracingVectorStore
   ↓
MilvusVectorStore

RagPipeline
   ↓
TracingPromptService
   ↓
PromptBuilder

RagPipeline
   ↓
TracingLlmService
   ↓
OllamaLlmService
```

这才更符合你说的：

> 核心步骤不知道钩子干了什么，钩子只在外面观察。

---

# Step 1：新增 RagTraceScope

我们需要一个统一 `traceId`。否则每个 Decorator 自己创建 traceId，会导致一次问答分裂成多个 Trace。

新建：

```text
src/main/java/com/ai/rag/refactor/trace/RagTraceScope.java
```

代码：

```java
package com.ai.rag.refactor.trace;

import java.util.function.Supplier;

public final class RagTraceScope {

    private static final ThreadLocal<RagTraceContext> HOLDER = new ThreadLocal<>();

    private RagTraceScope() {
    }

    public static RagTraceContext current() {
        RagTraceContext context = HOLDER.get();

        if (context == null) {
            throw new IllegalStateException("No RagTraceContext bound to current thread");
        }

        return context;
    }

    public static <T> T runWith(RagTraceContext context, Supplier<T> action) {
        RagTraceContext previous = HOLDER.get();

        HOLDER.set(context);

        try {
            return action.get();
        } finally {
            if (previous == null) {
                HOLDER.remove();
            } else {
                HOLDER.set(previous);
            }
        }
    }
}
```

这里用到了 Java 的 `ThreadLocal`。

它的作用是：

```text
一次 RAG 请求开始时，把 traceContext 绑定到当前线程
后面的 Embedding / VectorSearch / Prompt / LLM 都能拿到同一个 traceId
```

---

# Step 2：创建 PromptService 接口

因为 `PromptBuilder` 之前是一个具体类，不适合被 Decorator 包装。

新建：

```text
src/main/java/com/ai/rag/prompt/PromptService.java
```

代码：

```java
package com.ai.rag.prompt;

import java.util.List;

public interface PromptService {

    String build(String question, List<String> contexts);
}
```

---

# Step 3：修改 PromptBuilder

打开：

```text
src/main/java/com/ai/rag/prompt/PromptBuilder.java
```

把类声明改成：

```java
package com.ai.rag.prompt;

import java.util.List;

public class PromptBuilder implements PromptService {

    @Override
    public String build(String question, List<String> contexts) {

        StringBuilder contextBuilder = new StringBuilder();

        for (int i = 0; i < contexts.size(); i++) {
            contextBuilder
                    .append("【资料")
                    .append(i + 1)
                    .append("】\n")
                    .append(contexts.get(i))
                    .append("\n\n");
        }

        return """
                你是一个严谨的知识问答助手。
                
                请只根据下面给定的资料回答问题。
                如果资料中没有答案，请回答：资料中没有足够信息。
                
                资料：
                %s
                
                问题：
                %s
                
                请用中文给出清晰、简洁的回答。
                """.formatted(contextBuilder, question);
    }
}
```

---

# Step 4：创建 TracingEmbeddingService

新建：

```text
src/main/java/com/ai/rag/refactor/trace/TracingEmbeddingService.java
```

代码：

```java
package com.ai.rag.refactor.trace;

import com.ai.rag.embedding.EmbeddingService;

import java.util.List;

public class TracingEmbeddingService implements EmbeddingService {

    private final EmbeddingService delegate;
    private final StepExecutor stepExecutor;

    public TracingEmbeddingService(
            EmbeddingService delegate,
            StepExecutor stepExecutor
    ) {
        this.delegate = delegate;
        this.stepExecutor = stepExecutor;
    }

    @Override
    public List<Float> embed(String text) {
        return stepExecutor.execute(
                RagTraceScope.current(),
                RagStep.QUESTION_EMBEDDING,
                text,
                () -> delegate.embed(text)
        );
    }
}
```

注意：
`OllamaEmbeddingService` 不知道 Trace 存在。
Trace 能力是包在外面的。

---

# Step 5：创建 TracingVectorStore

新建：

```text
src/main/java/com/ai/rag/refactor/trace/TracingVectorStore.java
```

代码：

```java
package com.ai.rag.refactor.trace;

import com.ai.rag.vector.VectorStore;

import java.util.List;

public class TracingVectorStore implements VectorStore {

    private final VectorStore delegate;
    private final StepExecutor stepExecutor;

    public TracingVectorStore(
            VectorStore delegate,
            StepExecutor stepExecutor
    ) {
        this.delegate = delegate;
        this.stepExecutor = stepExecutor;
    }

    @Override
    public void insert(String id, List<Float> vector, String text) {
        delegate.insert(id, vector, text);
    }

    @Override
    public List<String> search(List<Float> queryVector, int topK) {
        return stepExecutor.execute(
                RagTraceScope.current(),
                RagStep.VECTOR_SEARCH,
                queryVector,
                () -> delegate.search(queryVector, topK)
        );
    }
}
```

这里暂时只跟踪 `search`，不跟踪 `insert`。
因为当前课程聚焦问答链路，不是入库链路。

---

# Step 6：创建 TracingPromptService

新建：

```text
src/main/java/com/ai/rag/refactor/trace/TracingPromptService.java
```

代码：

```java
package com.ai.rag.refactor.trace;

import com.ai.rag.prompt.PromptService;

import java.util.List;

public class TracingPromptService implements PromptService {

    private final PromptService delegate;
    private final StepExecutor stepExecutor;

    public TracingPromptService(
            PromptService delegate,
            StepExecutor stepExecutor
    ) {
        this.delegate = delegate;
        this.stepExecutor = stepExecutor;
    }

    @Override
    public String build(String question, List<String> contexts) {
        return stepExecutor.execute(
                RagTraceScope.current(),
                RagStep.PROMPT_BUILD,
                contexts,
                () -> delegate.build(question, contexts)
        );
    }
}
```

---

# Step 7：创建 TracingLlmService

新建：

```text
src/main/java/com/ai/rag/refactor/trace/TracingLlmService.java
```

代码：

```java
package com.ai.rag.refactor.trace;

import com.ai.rag.llm.LlmService;

public class TracingLlmService implements LlmService {

    private final LlmService delegate;
    private final StepExecutor stepExecutor;

    public TracingLlmService(
            LlmService delegate,
            StepExecutor stepExecutor
    ) {
        this.delegate = delegate;
        this.stepExecutor = stepExecutor;
    }

    @Override
    public String generate(String prompt) {
        return stepExecutor.execute(
                RagTraceScope.current(),
                RagStep.LLM_GENERATE,
                prompt,
                () -> delegate.generate(prompt)
        );
    }
}
```

---

# Step 8：还原 VectorStoreRetriever，让它不再直接接触 StepExecutor

打开：

```text
src/main/java/com/ai/rag/refactor/retriever/VectorStoreRetriever.java
```

改成：

```java
package com.ai.rag.refactor.retriever;

import com.ai.rag.embedding.EmbeddingService;
import com.ai.rag.vector.VectorStore;

import java.util.List;

public class VectorStoreRetriever implements Retriever {

    private final EmbeddingService embeddingService;
    private final VectorStore vectorStore;
    private final int topK;

    public VectorStoreRetriever(
            EmbeddingService embeddingService,
            VectorStore vectorStore,
            int topK
    ) {
        this.embeddingService = embeddingService;
        this.vectorStore = vectorStore;
        this.topK = topK;
    }

    @Override
    public List<String> retrieve(String question) {

        List<Float> queryVector = embeddingService.embed(question);

        return vectorStore.search(queryVector, topK);
    }
}
```

这一步非常关键。

现在：

```text
VectorStoreRetriever 只负责检索流程
Embedding 日志由 TracingEmbeddingService 负责
Vector Search 日志由 TracingVectorStore 负责
```

---

# Step 9：修改 RagPipeline

打开：

```text
src/main/java/com/ai/rag/refactor/pipeline/RagPipeline.java
```

改成：

```java
package com.ai.rag.refactor.pipeline;

import com.ai.rag.llm.LlmService;
import com.ai.rag.prompt.PromptService;
import com.ai.rag.refactor.model.RagContext;
import com.ai.rag.refactor.model.RagResponse;
import com.ai.rag.refactor.retriever.Retriever;
import com.ai.rag.refactor.trace.RagStep;
import com.ai.rag.refactor.trace.RagTraceContext;
import com.ai.rag.refactor.trace.RagTraceScope;
import com.ai.rag.refactor.trace.StepExecutor;

import java.util.List;

public class RagPipeline {

    private final Retriever retriever;
    private final PromptService promptService;
    private final LlmService llmService;
    private final StepExecutor stepExecutor;

    public RagPipeline(
            Retriever retriever,
            PromptService promptService,
            LlmService llmService,
            StepExecutor stepExecutor
    ) {
        this.retriever = retriever;
        this.promptService = promptService;
        this.llmService = llmService;
        this.stepExecutor = stepExecutor;
    }

    public RagResponse run(String question) {

        RagTraceContext traceContext = RagTraceContext.create();

        return RagTraceScope.runWith(traceContext, () -> {

            String tracedQuestion = stepExecutor.execute(
                    traceContext,
                    RagStep.QUESTION_RECEIVED,
                    question,
                    () -> question
            );

            List<String> contexts = retriever.retrieve(tracedQuestion);

            String prompt = promptService.build(tracedQuestion, contexts);

            String answer = llmService.generate(prompt);

            RagContext ragContext = new RagContext(
                    tracedQuestion,
                    contexts,
                    prompt
            );

            RagResponse response = new RagResponse(
                    ragContext,
                    answer
            );

            return stepExecutor.execute(
                    traceContext,
                    RagStep.ANSWER_OUTPUT,
                    response,
                    () -> response
            );
        });
    }
}
```

现在 `RagPipeline` 只保留两个流程级边界：

```text
QUESTION_RECEIVED
ANSWER_OUTPUT
```

中间的：

```text
QUESTION_EMBEDDING
VECTOR_SEARCH
PROMPT_BUILD
LLM_GENERATE
```

全部交给 Decorator。

---

# Step 10：修改 RagBuilder

打开：

```text
src/main/java/com/ai/rag/refactor/builder/RagBuilder.java
```

改成完整版本：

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
import com.ai.rag.refactor.trace.ConsoleRagTraceHook;
import com.ai.rag.refactor.trace.StepExecutor;
import com.ai.rag.refactor.trace.TracingEmbeddingService;
import com.ai.rag.refactor.trace.TracingLlmService;
import com.ai.rag.refactor.trace.TracingPromptService;
import com.ai.rag.refactor.trace.TracingVectorStore;
import com.ai.rag.vector.MilvusVectorStore;
import com.ai.rag.vector.VectorStore;

import java.util.List;

public class RagBuilder {

    private RagConfig config = RagConfig.defaultConfig();

    public RagBuilder withConfig(RagConfig config) {
        this.config = config;
        return this;
    }

    public RagFacade build() {

        StepExecutor stepExecutor = new StepExecutor(
                List.of(new ConsoleRagTraceHook())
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

---

# Step 11：TestRagFacade 不改

你的测试类仍然保持：

```java
RagFacade ragFacade = new RagBuilder()
        .build();

RagResponse response = ragFacade.ask(question);
```

这是正确的。

调用者完全不知道：

```text
TracingEmbeddingService
TracingVectorStore
TracingPromptService
TracingLlmService
```

这些都是内部增强层。

---

# Step 12：运行

执行：

```bash
mvn clean compile
```

再运行：

```bash
mvn exec:java -Dexec.mainClass="com.ai.rag.refactor.demo.TestRagFacade"
```

---

# 本课验收标准

只看六点：

```text
1. TestRagFacade 不改
2. OllamaEmbeddingService 不写日志
3. MilvusVectorStore 不写日志
4. PromptBuilder 不写日志
5. OllamaLlmService 不写日志
6. 控制台仍然能看到 QUESTION_EMBEDDING / VECTOR_SEARCH / PROMPT_BUILD / LLM_GENERATE
```

---

# 架构结论

这节课之后，你的系统从：

```text
Pipeline 里显式包 StepExecutor
```

升级为：

```text
每个 Port 外面包一层 Tracing Decorator
```

这就是更纯的装饰者模式：

```text
不改原对象
不污染业务类
通过同接口包装增强能力
```

现在我们同时保留了两类边界：

```text
Pipeline 负责流程级边界：
QUESTION_RECEIVED
ANSWER_OUTPUT

Decorator 负责组件级边界：
QUESTION_EMBEDDING
VECTOR_SEARCH
PROMPT_BUILD
LLM_GENERATE
```

这才是更合理的企业级 Trace 结构。

