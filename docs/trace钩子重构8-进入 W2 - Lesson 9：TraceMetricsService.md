进入 **W2 - Lesson 9：TraceMetricsService**

这一课只做一件事：

> 把 Trace 事件进一步统计成“指标”，让系统能回答：哪一步最慢？总耗时多少？每一步耗时多少？

前面两课是：

```text
TraceReplayService = 回放过程
TraceQueryService  = 筛选事件
```

这一课是：

```text
TraceMetricsService = 统计指标
```

---

# 1. 本课目标

我们要得到类似这样的输出：

```text
========== TRACE METRICS ==========
traceId = xxx
totalCost = 8321ms
slowestStep = LLM_GENERATE
slowestCost = 7900ms

COST BY STEP:
QUESTION_RECEIVED = 0ms
QUESTION_EMBEDDING = 120ms
VECTOR_SEARCH = 35ms
PROMPT_BUILD = 1ms
LLM_GENERATE = 7900ms
ANSWER_OUTPUT = 0ms
```

这一步的价值是：

```text
TraceEvent → Metrics
运行过程 → 性能指标
```

---

# 2. 创建 metrics 包

在项目根目录执行：

```bash
cd /data/projects/ai-rag-system
mkdir -p src/main/java/com/ai/rag/refactor/trace/metrics
```

---

# 3. 创建 TraceMetrics.java

路径：

```text
src/main/java/com/ai/rag/refactor/trace/metrics/TraceMetrics.java
```

代码：

```java
package com.ai.rag.refactor.trace.metrics;

import com.ai.rag.refactor.trace.RagStep;

import java.util.Map;

public record TraceMetrics(
        String traceId,
        long totalCostMs,
        RagStep slowestStep,
        long slowestCostMs,
        Map<RagStep, Long> costByStep
) {
}
```

这个类是指标结果对象。

它不负责计算，只负责保存统计结果。

---

# 4. 创建 TraceMetricsService.java

路径：

```text
src/main/java/com/ai/rag/refactor/trace/metrics/TraceMetricsService.java
```

代码：

```java
package com.ai.rag.refactor.trace.metrics;

import com.ai.rag.refactor.trace.RagStep;
import com.ai.rag.refactor.trace.RagTraceEvent;
import com.ai.rag.refactor.trace.RagTracePhase;
import com.ai.rag.refactor.trace.repository.TraceRepository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TraceMetricsService {

    private final TraceRepository repository;

    public TraceMetricsService(TraceRepository repository) {
        this.repository = repository;
    }

    public TraceMetrics calculate(String traceId) {

        List<RagTraceEvent> successEvents = repository.findByTraceId(traceId)
                .stream()
                .filter(event -> event.phase() == RagTracePhase.SUCCESS)
                .toList();

        Map<RagStep, Long> costByStep = new LinkedHashMap<>();

        long totalCost = 0;
        RagStep slowestStep = null;
        long slowestCost = 0;

        for (RagTraceEvent event : successEvents) {

            long cost = event.costMs();

            totalCost += cost;

            costByStep.merge(
                    event.step(),
                    cost,
                    Long::sum
            );

            if (cost > slowestCost) {
                slowestCost = cost;
                slowestStep = event.step();
            }
        }

        return new TraceMetrics(
                traceId,
                totalCost,
                slowestStep,
                slowestCost,
                costByStep
        );
    }
}
```

---

# 5. 这段代码在做什么？

它只看成功事件：

```java
.filter(event -> event.phase() == RagTracePhase.SUCCESS)
```

原因是：

```text
START 事件没有真实耗时
ERROR 事件属于错误分析
SUCCESS 事件才代表一次步骤正常完成
```

然后它统计三类指标：

```text
1. totalCostMs   总耗时
2. slowestStep   最慢步骤
3. costByStep    每一步耗时
```

---

# 6. 修改 TestRagFacade

打开：

```text
src/main/java/com/ai/rag/refactor/demo/TestRagFacade.java
```

增加 import：

```java
import com.ai.rag.refactor.trace.metrics.TraceMetrics;
import com.ai.rag.refactor.trace.metrics.TraceMetricsService;
```

然后在 `TraceQueryService` 那部分后面，加这一段：

```java
TraceMetricsService metricsService = new TraceMetricsService(traceRepository);

TraceMetrics metrics = metricsService.calculate(response.context().traceId());

System.out.println("\n========== TRACE METRICS ==========");

System.out.println("traceId = " + metrics.traceId());
System.out.println("totalCost = " + metrics.totalCostMs() + "ms");
System.out.println("slowestStep = " + metrics.slowestStep());
System.out.println("slowestCost = " + metrics.slowestCostMs() + "ms");

System.out.println("\nCOST BY STEP:");
metrics.costByStep().forEach((step, cost) -> {
    System.out.println(step + " = " + cost + "ms");
});
```

---

# 7. 运行

```bash
mvn clean compile
mvn exec:java -Dexec.mainClass="com.ai.rag.refactor.demo.TestRagFacade"
```

你应该能看到新增的：

```text
========== TRACE METRICS ==========
```

正常情况下，最慢步骤大概率是：

```text
LLM_GENERATE
```

因为本地 LLM 生成通常比 embedding 和 Milvus search 慢得多。

---

# 8. 本课验收标准

这四点成立就通过：

```text
1. TraceMetrics 类存在
2. TraceMetricsService 能根据 traceId 生成指标
3. 能输出 totalCostMs
4. 能输出 slowestStep 和 costByStep
```

---

# 9. 架构意义

现在你的 Trace 子系统已经有三类能力：

```text
TraceReplayService   = 回放一次运行过程
TraceQueryService    = 查询某类事件
TraceMetricsService  = 统计性能指标
```

这已经开始像一个真实的 AI Debug 系统了。

当前结构是：

```text
TraceRepository
   ├── TraceReplayService
   ├── TraceQueryService
   └── TraceMetricsService
```

也就是说：

```text
TraceRepository 保存原始事实
Replay / Query / Metrics 从不同角度解释这些事实
```

这是很重要的架构思想。

---

# 10. 下一课建议

下一课进入：

```text
W2 - Lesson 10：TraceReportService
```

把 Replay、Query、Metrics 合并成一个可读报告：

```text
一次 RAG 请求：
- 问了什么
- 检索了什么
- Prompt 是什么
- 答案是什么
- 哪一步最慢
- 总耗时多少
- 有没有错误
```

这样 Trace 系统就从“数据能力”升级成“诊断能力”。

