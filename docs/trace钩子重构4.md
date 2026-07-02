进入 **W2 - Lesson 6：TraceRepository**

这一课只做一件事：

> 把 `MemoryTraceSink` 里的“事件保存能力”拆出来，形成独立的 `TraceRepository`。

---

# 1. 为什么要继续拆？

上一课你的结构是：

```text
StepExecutor
   ↓
SinkRagTraceHook
   ↓
RagTraceSink
      ├── ConsoleRagTraceSink
      └── MemoryTraceSink
```

`MemoryTraceSink` 能跑，但它有一个架构问题：

```text
MemoryTraceSink = Trace 输出端 + Trace 存储仓库
```

也就是说，它同时做了两件事：

```text
1. 接收 TraceEvent
2. 保存 TraceEvent
```

这在学习阶段可以，但架构上不够干净。

---

# 2. 本课目标结构

我们要改成：

```text
StepExecutor
   ↓
SinkRagTraceHook
   ↓
RepositoryTraceSink
   ↓
TraceRepository
   ↓
InMemoryTraceRepository
```

职责拆分为：

```text
RagTraceSink        = Trace 输出入口
TraceRepository    = Trace 存储接口
InMemoryRepository = 内存存储实现
```

这样以后你要换成：

```text
FileTraceRepository
DatabaseTraceRepository
RedisTraceRepository
```

就不会影响 `StepExecutor / RagPipeline / Decorator`。

---

# 3. 当前架构判断

上一课的 `MemoryTraceSink` 不是错。

它是阶段性正确代码。

但是现在我们要从：

```text
能保存 Trace
```

升级为：

```text
Trace 存储可替换
```

这一步非常关键，因为它开始接近企业级的 Repository 模式。

---

# 4. 创建 repository 包

在项目根目录执行：

```bash
cd /data/projects/ai-rag-system
mkdir -p src/main/java/com/ai/rag/refactor/trace/repository
```

---

# 5. 创建 TraceRepository 接口

文件路径：

```text
src/main/java/com/ai/rag/refactor/trace/repository/TraceRepository.java
```

代码：

```java
package com.ai.rag.refactor.trace.repository;

import com.ai.rag.refactor.trace.RagTraceEvent;

import java.util.List;

public interface TraceRepository {

    void save(RagTraceEvent event);

    List<RagTraceEvent> findAll();

    List<RagTraceEvent> findByTraceId(String traceId);

    void clear();
}
```

这个接口的职责非常单纯：

```text
保存 TraceEvent
查询 TraceEvent
清空 TraceEvent
```

它不关心：

```text
事件从哪里来
事件要不要打印
事件未来存到数据库还是内存
```

---

# 6. 创建 InMemoryTraceRepository

文件路径：

```text
src/main/java/com/ai/rag/refactor/trace/repository/InMemoryTraceRepository.java
```

代码：

```java
package com.ai.rag.refactor.trace.repository;

import com.ai.rag.refactor.trace.RagTraceEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class InMemoryTraceRepository implements TraceRepository {

    private final List<RagTraceEvent> events =
            Collections.synchronizedList(new ArrayList<>());

    @Override
    public void save(RagTraceEvent event) {
        events.add(event);
    }

    @Override
    public List<RagTraceEvent> findAll() {
        synchronized (events) {
            return new ArrayList<>(events);
        }
    }

    @Override
    public List<RagTraceEvent> findByTraceId(String traceId) {
        synchronized (events) {
            return events.stream()
                    .filter(event -> event.traceId().equals(traceId))
                    .toList();
        }
    }

    @Override
    public void clear() {
        events.clear();
    }
}
```

这就是一个最小内存仓库。

严格说，它不是生产级最终方案，因为：

```text
进程重启会丢
内存可能增长
没有分页
没有过期清理
```

但它非常适合现在教学阶段。

---

# 7. 创建 RepositoryTraceSink

文件路径：

```text
src/main/java/com/ai/rag/refactor/trace/RepositoryTraceSink.java
```

代码：

```java
package com.ai.rag.refactor.trace;

import com.ai.rag.refactor.trace.repository.TraceRepository;

public class RepositoryTraceSink implements RagTraceSink {

    private final TraceRepository traceRepository;

    public RepositoryTraceSink(TraceRepository traceRepository) {
        this.traceRepository = traceRepository;
    }

    @Override
    public void write(RagTraceEvent event) {
        traceRepository.save(event);
    }
}
```

这个类非常重要。

它是连接两层的适配器：

```text
RagTraceSink
   ↓
TraceRepository
```

它的职责不是存储，而是：

```text
把 Trace 事件转交给 Repository
```

---

# 8. MemoryTraceSink 怎么处理？

先不要删。

它可以保留在项目里，作为上一课的阶段性代码。

但从 Lesson 6 开始，我们不再使用它。

新的推荐结构是：

```text
RepositoryTraceSink + InMemoryTraceRepository
```

---

# 9. 修改 TestRagFacade

打开：

```text
src/main/java/com/ai/rag/refactor/demo/TestRagFacade.java
```

把之前的 `MemoryTraceSink` 改成 `InMemoryTraceRepository + RepositoryTraceSink`。

完整代码如下：

```java
package com.ai.rag.refactor.demo;

import com.ai.rag.refactor.builder.RagBuilder;
import com.ai.rag.refactor.facade.RagFacade;
import com.ai.rag.refactor.model.RagResponse;
import com.ai.rag.refactor.trace.RagTraceEvent;
import com.ai.rag.refactor.trace.RepositoryTraceSink;
import com.ai.rag.refactor.trace.repository.InMemoryTraceRepository;
import com.ai.rag.refactor.trace.repository.TraceRepository;

import java.util.List;

public class TestRagFacade {

    public static void main(String[] args) {

        String question = "什么是信息化？";

        TraceRepository traceRepository = new InMemoryTraceRepository();

        RagFacade ragFacade = new RagBuilder()
                .withTraceSink(new RepositoryTraceSink(traceRepository))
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

        System.out.println("\n========== TRACE EVENTS FROM REPOSITORY ==========");

        List<RagTraceEvent> events =
                traceRepository.findByTraceId(response.context().traceId());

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

# 10. RagBuilder 不需要改

你上一课已经让 `RagBuilder` 支持：

```java
.withTraceSink(...)
```

所以这一课不用动 `RagBuilder`。

这是好现象。

说明上一课的扩展点设计是有效的。

现在你只是新增了一个 Sink 类型：

```text
RepositoryTraceSink
```

而不是修改 Builder 的核心逻辑。

---

# 11. 运行

```bash
mvn clean compile
```

然后：

```bash
mvn exec:java -Dexec.mainClass="com.ai.rag.refactor.demo.TestRagFacade"
```

---

# 12. 预期输出

你应该还能看到控制台 Trace，因为 `RagBuilder` 默认自带 `ConsoleRagTraceSink`。

同时最后会看到：

```text
========== TRACE EVENTS FROM REPOSITORY ==========
START | QUESTION_RECEIVED | cost=0ms
SUCCESS | QUESTION_RECEIVED | cost=0ms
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

# 13. 本课验收标准

五点成立就通过：

```text
1. TraceRepository 接口存在
2. InMemoryTraceRepository 实现 TraceRepository
3. RepositoryTraceSink 实现 RagTraceSink
4. TestRagFacade 不再直接使用 MemoryTraceSink
5. 能通过 traceRepository.findByTraceId(traceId) 查到本次运行事件
```

---

# 14. 架构意义

上一课：

```text
MemoryTraceSink = Sink + Store
```

这一课：

```text
RepositoryTraceSink = 事件接收适配器
TraceRepository     = 存储接口
InMemoryRepository  = 存储实现
```

这一步本质是：

```text
把“输出能力”和“存储能力”分离
```

这就是架构设计里的一个重要原则：

> 职责拆开，变化隔离。

---

# 15. 当前 Trace 子系统结构

现在你的 Trace 系统已经比较清楚了：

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

这已经不是简单日志了，而是一个可扩展 Trace 子系统。

下一课建议进入：

```text
W2 - Lesson 7：TraceReplayService
```

也就是基于 `TraceRepository`，把一次 RAG 运行过程按 traceId 回放出来。

