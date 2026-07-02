对，这个报错我能精确定位。

# 结论

问题在这里：

```java
events.sort(...)
```

你的 `events` 是从这里来的：

```java
repository.findByTraceId(traceId)
```

而 `InMemoryTraceRepository` 里用了：

```java
.toList()
```

在 Java 16+ 以后，`stream().toList()` 返回的是**不可修改 List**。

所以你再执行：

```java
events.sort(...)
```

就会报：

```text
UnsupportedOperationException
```

---

# 这次错误本质

不是 RAG 问题。
不是 TraceRepository 问题。
是 Java 集合问题：

```text
不可变 List 不能排序
```

---

# 严格修复方案

更重要的是，我要纠正我之前 `TraceReplayService` 的一个设计问题：

```java
events.sort(Comparator
        .comparing((RagTraceEvent e) -> e.step().name())
        .thenComparing(e -> e.phase().name()));
```

这个排序逻辑**不够正确**。

因为 Trace 回放应该按照：

```text
事件真实发生顺序
```

而不是按照：

```text
step 名字字母顺序
```

你的 `InMemoryTraceRepository` 本身就是按事件写入顺序保存的，所以这里**不应该排序**。

---

# 直接替换 TraceReplayService

路径：

```text
src/main/java/com/ai/rag/refactor/trace/replay/TraceReplayService.java
```

替换成下面完整代码：

```java
package com.ai.rag.refactor.trace.replay;

import com.ai.rag.refactor.trace.RagTraceEvent;
import com.ai.rag.refactor.trace.repository.TraceRepository;

import java.util.ArrayList;
import java.util.List;

public class TraceReplayService {

    private final TraceRepository repository;

    public TraceReplayService(TraceRepository repository) {
        this.repository = repository;
    }

    /**
     * 按 TraceEvent 的真实写入顺序回放一次完整 Trace。
     */
    public List<ReplayFrame> replay(String traceId) {

        List<RagTraceEvent> events = new ArrayList<>(
                repository.findByTraceId(traceId)
        );

        List<ReplayFrame> frames = new ArrayList<>();

        int index = 0;

        for (RagTraceEvent event : events) {

            ReplayFrame frame = new ReplayFrame(
                    index++,
                    event.traceId(),
                    event.step(),
                    event.phase(),
                    event.inputSummary(),
                    event.outputSummary(),
                    event.costMs()
            );

            frames.add(frame);
        }

        return frames;
    }
}
```

---

# 为什么这版更正确？

因为 Trace Replay 的核心不是“排序”，而是：

```text
按照事件发生顺序播放
```

你的事件写入顺序本来就是：

```text
QUESTION_RECEIVED START
QUESTION_RECEIVED SUCCESS
QUESTION_EMBEDDING START
QUESTION_EMBEDDING SUCCESS
VECTOR_SEARCH START
VECTOR_SEARCH SUCCESS
PROMPT_BUILD START
PROMPT_BUILD SUCCESS
LLM_GENERATE START
LLM_GENERATE SUCCESS
ANSWER_OUTPUT START
ANSWER_OUTPUT SUCCESS
```

所以不需要排序。

---

# 再运行

```bash
mvn clean compile
mvn exec:java -Dexec.mainClass="com.ai.rag.refactor.demo.TestRagFacade"
```

预期这次 `TRACE REPLAY` 能正常输出。

---

# Java基础补充

以后你看到：

```java
stream().toList()
```

要记住：

```text
它返回的 List 不保证可修改
```

如果后面要排序、add、remove，必须写成：

```java
List<T> list = new ArrayList<>(streamResult);
```

这就是这次问题的核心。

