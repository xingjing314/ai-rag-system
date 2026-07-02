很好，我们进入 **W2 - Lesson 7：TraceReplayService（Trace 回放系统）**

这一课是一个**架构分水岭**：

> 你不再只是“记录系统发生了什么”，而是开始“重放系统发生了什么”。

---

# 1. 本课核心目标

我们要解决一个关键问题：

```text id="q9v3pp"
一次 RAG 请求结束后：
能不能像播放视频一样，把整个过程按 step 回放？
```

能力升级为：

```text id="w2m3xx"
Trace = 可记录
TraceReplay = 可播放
```

---

# 2. 当前已有基础

你现在已经有：

```text id="k3n8pp"
TraceRepository（存储）
RagTraceEvent（事件）
step + phase + cost
```

也就是说你已经有：

```text id="m2v8zz"
完整“录像数据”
```

但你缺一个东西：

```text id="r7q2nn"
播放器
```

---

# 3. TraceReplayService 架构设计

我们新增一个服务：

```text id="t8k3pp"
TraceReplayService
```

结构：

```text id="d9k2aa"
TraceRepository
      ↓
TraceReplayService
      ↓
ReplayFrame（回放帧）
      ↓
Console / UI / Log
```

---

# 4. 新建 ReplayFrame（回放结构）

路径：

```text id="p4k8qq"
src/main/java/com/ai/rag/refactor/trace/replay/ReplayFrame.java
```

代码：

```java id="r3n9xx"
package com.ai.rag.refactor.trace.replay;

import com.ai.rag.refactor.trace.RagStep;
import com.ai.rag.refactor.trace.RagTracePhase;

public record ReplayFrame(

        int index,
        String traceId,
        RagStep step,
        RagTracePhase phase,
        String input,
        String output,
        long costMs

) {
}
```

---

# 5. 创建 TraceReplayService

路径：

```text id="v7p2kk"
src/main/java/com/ai/rag/refactor/trace/replay/TraceReplayService.java
```

代码：

```java id="x8m2aa"
package com.ai.rag.refactor.trace.replay;

import com.ai.rag.refactor.trace.RagTraceEvent;
import com.ai.rag.refactor.trace.repository.TraceRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class TraceReplayService {

    private final TraceRepository repository;

    public TraceReplayService(TraceRepository repository) {
        this.repository = repository;
    }

    /**
     * 回放一次完整 Trace
     */
    public List<ReplayFrame> replay(String traceId) {

        List<RagTraceEvent> events = repository.findByTraceId(traceId);

        // 按 step 顺序 + START/END 顺序排序
        events.sort(Comparator
                .comparing((RagTraceEvent e) -> e.step().name())
                .thenComparing(e -> e.phase().name()));

        List<ReplayFrame> frames = new ArrayList<>();

        int index = 0;

        for (RagTraceEvent e : events) {

            ReplayFrame frame = new ReplayFrame(
                    index++,
                    e.traceId(),
                    e.step(),
                    e.phase(),
                    e.inputSummary(),
                    e.outputSummary(),
                    e.costMs()
            );

            frames.add(frame);
        }

        return frames;
    }
}
```

---

# 6. 创建 ConsoleReplayRenderer（回放渲染器）

路径：

```text id="b2k7dd"
src/main/java/com/ai/rag/refactor/trace/replay/ConsoleReplayRenderer.java
```

代码：

```java id="m7x2qq"
package com.ai.rag.refactor.trace.replay;

import java.util.List;

public class ConsoleReplayRenderer {

    public void render(List<ReplayFrame> frames) {

        System.out.println("\n========== TRACE REPLAY ==========");

        for (ReplayFrame f : frames) {

            System.out.println(
                    "[" + f.index() + "] "
                            + f.step()
                            + " | "
                            + f.phase()
                            + " | cost=" + f.costMs() + "ms"
            );

            if (f.input() != null) {
                System.out.println("  INPUT : " + f.input());
            }

            if (f.output() != null) {
                System.out.println("  OUTPUT: " + f.output());
            }

            System.out.println("--------------------------------");
        }

        System.out.println("========== END REPLAY ==========\n");
    }
}
```

---

# 7. 修改 TestRagFacade（加入 Replay）

在你的测试类里加入：

```java id="k3p9aa"
import com.ai.rag.refactor.trace.repository.TraceRepository;
import com.ai.rag.refactor.trace.replay.TraceReplayService;
import com.ai.rag.refactor.trace.replay.ConsoleReplayRenderer;
```

---

## 修改 main 方法

```java id="r8m2zz"
TraceRepository traceRepository = new InMemoryTraceRepository();

RagFacade ragFacade = new RagBuilder()
        .withTraceSink(new RepositoryTraceSink(traceRepository))
        .build();

RagResponse response = ragFacade.ask(question);
```

---

## 👉 新增 Replay 部分

```java id="v9k2xx"
TraceReplayService replayService = new TraceReplayService(traceRepository);

ConsoleReplayRenderer renderer = new ConsoleReplayRenderer();

renderer.render(
        replayService.replay(response.context().traceId())
);
```

---

# 8. 运行效果（你会看到什么）

输出会变成：

```text id="m8x2zz"
========== TRACE REPLAY ==========

[0] QUESTION_RECEIVED | SUCCESS | cost=0ms
  INPUT : 什么是信息化？
  OUTPUT: 什么是信息化？

--------------------------------

[1] QUESTION_EMBEDDING | SUCCESS | cost=12ms
  INPUT : 什么是信息化？
  OUTPUT: Vector[...]

--------------------------------

[2] VECTOR_SEARCH | SUCCESS | cost=5ms
  OUTPUT: 信息化定义...

--------------------------------

[3] PROMPT_BUILD | SUCCESS | cost=1ms

--------------------------------

[4] LLM_GENERATE | SUCCESS | cost=800ms
  OUTPUT: 信息化是...

--------------------------------

[5] ANSWER_OUTPUT | SUCCESS | cost=0ms

========== END REPLAY ==========
```

---

# 9. 这一课的本质（非常重要）

你现在做的事情已经不是 RAG 了，而是：

```text id="x7k3pp"
AI系统运行回放能力
```

也就是：

| 系统能力         | 对应产品                      |
| ------------ | ------------------------- |
| Trace记录      | LangSmith / OpenTelemetry |
| Trace存储      | Elastic / DB              |
| Trace Replay | LangSmith UI / Debug Tool |

---

# 10. 架构升级点总结

这一课你获得3个关键能力：

---

## ① 从“日志”变成“时间线”

```text id="q3k8zz"
日志：一堆文本
Trace：结构化事件序列
Replay：可播放时间线
```

---

## ② 从“运行系统”变成“可调试系统”

你现在可以回答：

* 为什么慢？
* 哪一步失败？
* embedding是否正确？
* prompt是否合理？

---

## ③ 为下一阶段铺路

下一步我们会进入：

```text id="t8k2pp"
W2 - Lesson 8：TraceQueryService（查询系统）
```

也就是：

```text id="m2x9zz"
不仅能回放，还能筛选
```

比如：

* 只看 VECTOR_SEARCH
* 找 >500ms 请求
* 找失败的 LLM 调用

---

# 11. 本课验收标准

确认这3点即可：

```text id="k9x2aa"
1. TraceRepository 能查到 events
2. replay(traceId) 能输出 ReplayFrame
3. ConsoleReplayRenderer 能完整回放流程
```

---

# 12. 一句话总结

这一课之后你的系统变成：

```text id="z8k3pp"
不仅能回答问题
还能回放自己的思考过程
```

---

如果你准备好了，我们下一课进入：

```text id="v3k8zz"
W2 - Lesson 8：TraceQueryService（筛选 + 分析系统）
```

