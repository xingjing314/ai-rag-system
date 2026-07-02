进入下一课：

# W2 - Lesson 8：TraceQueryService（Trace 查询系统）

这一课只做一件事：

> 在已经保存的 Trace 事件里，按条件筛选出我们关心的事件。

上一课我们做的是：

```text
TraceReplayService = 按 traceId 回放完整过程
```

这一课要做的是：

```text
TraceQueryService = 按条件查询 Trace 事件
```

---

# 1. 本课目标

我们现在已经有：

```text
TraceRepository
  ↓
保存所有 RagTraceEvent
```

但目前只能：

```java
findByTraceId(traceId)
```

这只能看一整条链路。

企业级系统还需要问这些问题：

```text
哪一步最慢？
LLM_GENERATE 花了多久？
有没有 ERROR？
只看 VECTOR_SEARCH 事件可以吗？
超过 500ms 的步骤有哪些？
```

所以我们要新增：

```text
TraceQueryService
```

---

# 2. 创建 query 包

在项目根目录执行：

```bash
cd /data/projects/ai-rag-system
mkdir -p src/main/java/com/ai/rag/refactor/trace/query
```

---

# 3. 创建 TraceQueryService

文件路径：

```text
src/main/java/com/ai/rag/refactor/trace/query/TraceQueryService.java
```

代码：

```java
package com.ai.rag.refactor.trace.query;

import com.ai.rag.refactor.trace.RagStep;
import com.ai.rag.refactor.trace.RagTraceEvent;
import com.ai.rag.refactor.trace.RagTracePhase;
import com.ai.rag.refactor.trace.repository.TraceRepository;

import java.util.List;

public class TraceQueryService {

    private final TraceRepository repository;

    public TraceQueryService(TraceRepository repository) {
        this.repository = repository;
    }

    public List<RagTraceEvent> findByStep(String traceId, RagStep step) {
        return repository.findByTraceId(traceId)
                .stream()
                .filter(event -> event.step() == step)
                .toList();
    }

    public List<RagTraceEvent> findErrors(String traceId) {
        return repository.findByTraceId(traceId)
                .stream()
                .filter(event -> event.phase() == RagTracePhase.ERROR)
                .toList();
    }

    public List<RagTraceEvent> findSlowEvents(String traceId, long thresholdMs) {
        return repository.findByTraceId(traceId)
                .stream()
                .filter(event -> event.phase() == RagTracePhase.SUCCESS)
                .filter(event -> event.costMs() >= thresholdMs)
                .toList();
    }

    public long totalSuccessCost(String traceId) {
        return repository.findByTraceId(traceId)
                .stream()
                .filter(event -> event.phase() == RagTracePhase.SUCCESS)
                .mapToLong(RagTraceEvent::costMs)
                .sum();
    }
}
```

---

# 4. 这几个方法的意义

```java
findByStep(traceId, RagStep.LLM_GENERATE)
```

只看某一步，比如只看 LLM 调用。

```java
findErrors(traceId)
```

只看失败事件。

```java
findSlowEvents(traceId, 500)
```

找出耗时超过 500ms 的步骤。

```java
totalSuccessCost(traceId)
```

统计一次 RAG 运行里所有成功步骤的总耗时。

---

# 5. 修改 TestRagFacade

打开：

```text
src/main/java/com/ai/rag/refactor/demo/TestRagFacade.java
```

在 import 里加：

```java
import com.ai.rag.refactor.trace.RagStep;
import com.ai.rag.refactor.trace.query.TraceQueryService;
```

然后在你现有代码最后，也就是 `TraceReplayService` 回放之后，继续加这一段：

```java
TraceQueryService queryService = new TraceQueryService(traceRepository);

String traceId = response.context().traceId();

System.out.println("\n========== TRACE QUERY: LLM_GENERATE ==========");
for (RagTraceEvent event : queryService.findByStep(traceId, RagStep.LLM_GENERATE)) {
    System.out.println(
            event.phase()
                    + " | "
                    + event.step()
                    + " | cost="
                    + event.costMs()
                    + "ms"
                    + " | output="
                    + event.outputSummary()
    );
}

System.out.println("\n========== TRACE QUERY: SLOW EVENTS >= 500ms ==========");
for (RagTraceEvent event : queryService.findSlowEvents(traceId, 500)) {
    System.out.println(
            event.step()
                    + " | "
                    + event.phase()
                    + " | cost="
                    + event.costMs()
                    + "ms"
    );
}

System.out.println("\n========== TRACE QUERY: ERRORS ==========");
List<RagTraceEvent> errors = queryService.findErrors(traceId);
if (errors.isEmpty()) {
    System.out.println("No errors.");
} else {
    for (RagTraceEvent event : errors) {
        System.out.println(
                event.step()
                        + " | error="
                        + event.errorMessage()
        );
    }
}

System.out.println("\n========== TRACE QUERY: TOTAL SUCCESS COST ==========");
System.out.println(queryService.totalSuccessCost(traceId) + "ms");
```

---

# 6. 运行

```bash
mvn clean compile
mvn exec:java -Dexec.mainClass="com.ai.rag.refactor.demo.TestRagFacade"
```

---

# 7. 预期输出

你会看到原来的：

```text
RAG RESPONSE
TRACE EVENTS FROM REPOSITORY
TRACE REPLAY
```

后面新增：

```text
TRACE QUERY: LLM_GENERATE
TRACE QUERY: SLOW EVENTS >= 500ms
TRACE QUERY: ERRORS
TRACE QUERY: TOTAL SUCCESS COST
```

正常情况下，最慢的很可能是：

```text
LLM_GENERATE
```

因为本地大模型生成答案通常比 embedding、Milvus search、Prompt build 都慢。

---

# 8. 本课验收标准

四点成立就通过：

```text
1. TraceQueryService 存在
2. 可以按 RagStep 查询事件
3. 可以查慢事件
4. 可以查错误事件和总耗时
```

---

# 9. 架构意义

上一课：

```text
TraceReplayService = 回放一次完整运行过程
```

这一课：

```text
TraceQueryService = 从运行过程中筛选问题
```

区别是：

```text
Replay 关注“过程”
Query 关注“分析”
```

现在你的 Trace 子系统已经具备三层能力：

```text
TraceRepository     保存事件
TraceReplayService  回放事件
TraceQueryService   查询事件
```

这已经非常接近真实 AI 工程里的 Debug / Observability 子系统。

下一课建议进入：

```text
W2 - Lesson 9：TraceMetricsService
```

也就是把 Trace 事件进一步统计成指标：

```text
embedding 耗时
vector search 耗时
LLM 耗时
总耗时
最慢步骤
```

