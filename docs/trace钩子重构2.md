进入下一课：

# W2 - Lesson 4：TraceSink 抽象

这一课只做一件事：

> 把 Trace 事件的“产生”和“输出位置”分离。

上一课我们已经有：

```text
RagTraceHook
StepExecutor
TracingEmbeddingService
TracingVectorStore
TracingPromptService
TracingLlmService
```

但现在还有一个架构问题：

```text
ConsoleRagTraceHook 直接 System.out.println()
```

这说明 Hook 同时承担了两件事：

```text
1. 接收 Trace 事件
2. 决定 Trace 输出到哪里
```

这不够干净。

---

# 1. 本课目标

我们要拆成：

```text
RagTraceHook     负责接收事件
RagTraceSink     负责输出事件
ConsoleTraceSink 负责输出到控制台
```

结构变成：

```text
StepExecutor
   ↓
SinkRagTraceHook
   ↓
RagTraceSink
   ↓
ConsoleRagTraceSink
```

这样以后可以自然扩展：

```text
ConsoleRagTraceSink
FileRagTraceSink
MemoryRagTraceSink
DatabaseRagTraceSink
OpenTelemetryTraceSink
```

---

# 2. 创建 RagTraceSink

路径：

```text
src/main/java/com/ai/rag/refactor/trace/RagTraceSink.java
```

代码：

```java
package com.ai.rag.refactor.trace;

public interface RagTraceSink {

    void write(RagTraceEvent event);
}
```

这就是输出端口。

它只关心一件事：

```text
收到一个 RagTraceEvent，把它写出去
```

至于写到控制台、文件、数据库，它不知道。

---

# 3. 创建 ConsoleRagTraceSink

路径：

```text
src/main/java/com/ai/rag/refactor/trace/ConsoleRagTraceSink.java
```

代码：

```java
package com.ai.rag.refactor.trace;

public class ConsoleRagTraceSink implements RagTraceSink {

    @Override
    public void write(RagTraceEvent event) {

        System.out.println("\n[TRACE " + event.phase() + "]");
        System.out.println("traceId = " + event.traceId());
        System.out.println("step    = " + event.step());

        if (event.inputSummary() != null) {
            System.out.println("input   = " + event.inputSummary());
        }

        if (event.outputSummary() != null) {
            System.out.println("output  = " + event.outputSummary());
        }

        if (event.costMs() > 0) {
            System.out.println("cost    = " + event.costMs() + " ms");
        }

        if (event.errorMessage() != null) {
            System.out.println("error   = " + event.errorMessage());
        }
    }
}
```

现在控制台输出逻辑被放进了 Sink。

---

# 4. 创建 SinkRagTraceHook

路径：

```text
src/main/java/com/ai/rag/refactor/trace/SinkRagTraceHook.java
```

代码：

```java
package com.ai.rag.refactor.trace;

import java.util.List;

public class SinkRagTraceHook implements RagTraceHook {

    private final List<RagTraceSink> sinks;

    public SinkRagTraceHook(List<RagTraceSink> sinks) {
        this.sinks = sinks;
    }

    @Override
    public void onStart(RagTraceEvent event) {
        write(event);
    }

    @Override
    public void onSuccess(RagTraceEvent event) {
        write(event);
    }

    @Override
    public void onError(RagTraceEvent event) {
        write(event);
    }

    private void write(RagTraceEvent event) {
        for (RagTraceSink sink : sinks) {
            sink.write(event);
        }
    }
}
```

这个类的职责是：

```text
Hook 接收事件
然后转发给一个或多个 Sink
```

它不再自己打印。

---

# 5. 修改 RagBuilder

打开：

```text
src/main/java/com/ai/rag/refactor/builder/RagBuilder.java
```

找到这段：

```java
StepExecutor stepExecutor = new StepExecutor(
        List.of(new ConsoleRagTraceHook())
);
```

改成：

```java
StepExecutor stepExecutor = new StepExecutor(
        List.of(
                new SinkRagTraceHook(
                        List.of(new ConsoleRagTraceSink())
                )
        )
);
```

然后检查 import。

删除旧的：

```java
import com.ai.rag.refactor.trace.ConsoleRagTraceHook;
```

新增：

```java
import com.ai.rag.refactor.trace.ConsoleRagTraceSink;
import com.ai.rag.refactor.trace.SinkRagTraceHook;
```

---

# 6. TestRagFacade 不改

你的测试类继续保持：

```java
RagFacade ragFacade = new RagBuilder()
        .build();

RagResponse response = ragFacade.ask(question);
```

调用者仍然不知道 TraceSink 存在。

这才是对的。

---

# 7. 运行

```bash
mvn clean compile
```

然后：

```bash
mvn exec:java -Dexec.mainClass="com.ai.rag.refactor.demo.TestRagFacade"
```

预期仍然能看到：

```text
[TRACE START]
[TRACE SUCCESS]
QUESTION_RECEIVED
QUESTION_EMBEDDING
VECTOR_SEARCH
PROMPT_BUILD
LLM_GENERATE
ANSWER_OUTPUT
```

只是现在这些日志不是 `ConsoleRagTraceHook` 直接打印，而是：

```text
StepExecutor
   ↓
SinkRagTraceHook
   ↓
ConsoleRagTraceSink
```

---

# 8. 本课验收标准

这四点成立就通过：

```text
1. RagTraceSink 接口存在
2. ConsoleRagTraceSink 负责控制台输出
3. SinkRagTraceHook 负责把事件转发给 Sink
4. RagBuilder 不再直接使用 ConsoleRagTraceHook
```

---

# 9. 架构意义

上一课的结构是：

```text
StepExecutor
   ↓
ConsoleRagTraceHook
   ↓
System.out.println
```

这一课变成：

```text
StepExecutor
   ↓
SinkRagTraceHook
   ↓
RagTraceSink
   ↓
ConsoleRagTraceSink
```

这一步非常重要。

因为你现在把 Trace 系统拆成了三层：

```text
事件产生层：StepExecutor
事件分发层：RagTraceHook
事件输出层：RagTraceSink
```

这就是企业级可观测系统的基本形态。

下一课建议进入：

```text
W2 - Lesson 5：MemoryTraceSink
```

把 Trace 事件不仅打印出来，还暂存在内存里，为后面的 Debug 页面、Trace 回放、Checkpoint 做准备。

