进入 **W2 - Lesson 14：Golden Query 测试雏形**。

这一课只做一件事：

> 用一组固定问题，验证 RAG 检索结果是否符合预期。

这不是单元测试，也不是 LLM 评测。
这是企业级 RAG 里最早应该建立的 **回归测试雏形**。

---

# 1. 为什么需要 Golden Query？

你现在的系统已经能回答：

```text
什么是信息化？
```

但架构师必须继续问：

```text
我以后改 ChunkStrategy、换 Embedding、换 Milvus 参数、加 CacheRetriever 后，检索质量有没有变差？
```

如果没有固定测试集，你只能靠肉眼看答案。

这不够工程化。

所以我们要建立：

```text
固定问题
  ↓
预期命中关键词
  ↓
实际 RAG contexts
  ↓
判断是否通过
```

---

# 2. 本课目标结构

新增：

```text
golden/
├── GoldenQuery.java
├── GoldenQueryResult.java
└── GoldenQueryEvaluator.java

demo/
└── TestGoldenQuery.java
```

执行流程：

```text
GoldenQuery 列表
   ↓
RagFacade.ask(question)
   ↓
检查 response.context().contexts()
   ↓
判断 expectedKeywords 是否命中
   ↓
输出 PASS / FAIL
```

---

# 3. 创建 golden 包

```bash
cd /data/projects/ai-rag-system
mkdir -p src/main/java/com/ai/rag/refactor/golden
```

---

# 4. 创建 GoldenQuery.java

路径：

```text
src/main/java/com/ai/rag/refactor/golden/GoldenQuery.java
```

代码：

```java
package com.ai.rag.refactor.golden;

import java.util.List;

public record GoldenQuery(
        String id,
        String question,
        List<String> expectedKeywords
) {
}
```

它表示一条标准测试问题。

例如：

```text
问题：什么是信息化？
预期：检索结果里应该包含 “信息化” “动态” “智能化”
```

---

# 5. 创建 GoldenQueryResult.java

路径：

```text
src/main/java/com/ai/rag/refactor/golden/GoldenQueryResult.java
```

代码：

```java
package com.ai.rag.refactor.golden;

import java.util.List;

public record GoldenQueryResult(
        String id,
        String question,
        boolean passed,
        List<String> expectedKeywords,
        List<String> missingKeywords,
        String answer
) {
}
```

它表示一次 Golden Query 的执行结果。

---

# 6. 创建 GoldenQueryEvaluator.java

路径：

```text
src/main/java/com/ai/rag/refactor/golden/GoldenQueryEvaluator.java
```

代码：

```java
package com.ai.rag.refactor.golden;

import com.ai.rag.refactor.facade.RagFacade;
import com.ai.rag.refactor.model.RagResponse;

import java.util.ArrayList;
import java.util.List;

public class GoldenQueryEvaluator {

    private final RagFacade ragFacade;

    public GoldenQueryEvaluator(RagFacade ragFacade) {
        this.ragFacade = ragFacade;
    }

    public GoldenQueryResult evaluate(GoldenQuery query) {

        RagResponse response = ragFacade.ask(query.question());

        String joinedContexts = String.join(
                "\n",
                response.context().contexts()
        );

        List<String> missingKeywords = new ArrayList<>();

        for (String keyword : query.expectedKeywords()) {
            if (!joinedContexts.contains(keyword)) {
                missingKeywords.add(keyword);
            }
        }

        boolean passed = missingKeywords.isEmpty();

        return new GoldenQueryResult(
                query.id(),
                query.question(),
                passed,
                query.expectedKeywords(),
                missingKeywords,
                response.answer()
        );
    }

    public List<GoldenQueryResult> evaluateAll(List<GoldenQuery> queries) {

        List<GoldenQueryResult> results = new ArrayList<>();

        for (GoldenQuery query : queries) {
            results.add(evaluate(query));
        }

        return results;
    }
}
```

这里先检查 **contexts**，不是检查 answer。

原因很重要：

```text
Golden Query 初期重点验证检索质量
不是验证 LLM 表达质量
```

LLM 每次回答可能不同，但检索到的上下文应该稳定。

---

# 7. 创建测试类 TestGoldenQuery.java

路径：

```text
src/main/java/com/ai/rag/refactor/demo/TestGoldenQuery.java
```

代码：

```java
package com.ai.rag.refactor.demo;

import com.ai.rag.refactor.builder.RagBuilder;
import com.ai.rag.refactor.facade.RagFacade;
import com.ai.rag.refactor.golden.GoldenQuery;
import com.ai.rag.refactor.golden.GoldenQueryEvaluator;
import com.ai.rag.refactor.golden.GoldenQueryResult;

import java.util.List;

public class TestGoldenQuery {

    public static void main(String[] args) {

        RagFacade ragFacade = new RagBuilder()
                .build();

        GoldenQueryEvaluator evaluator =
                new GoldenQueryEvaluator(ragFacade);

        List<GoldenQuery> queries = List.of(
                new GoldenQuery(
                        "GQ-001",
                        "什么是信息化？",
                        List.of("信息化", "信息", "智能化")
                ),
                new GoldenQuery(
                        "GQ-002",
                        "国家信息化体系有哪些要素？",
                        List.of("国家信息化体系", "要素")
                ),
                new GoldenQuery(
                        "GQ-003",
                        "信息化和现代信息技术有什么关系？",
                        List.of("计算机", "网络", "通信")
                )
        );

        List<GoldenQueryResult> results =
                evaluator.evaluateAll(queries);

        int passed = 0;

        System.out.println("\n========== GOLDEN QUERY RESULT ==========");

        for (GoldenQueryResult result : results) {

            if (result.passed()) {
                passed++;
            }

            System.out.println("\n[" + result.id() + "]");
            System.out.println("question = " + result.question());
            System.out.println("status   = " + (result.passed() ? "PASS" : "FAIL"));

            if (!result.passed()) {
                System.out.println("missing  = " + result.missingKeywords());
            }

            System.out.println("answer   = " + shorten(result.answer()));
        }

        System.out.println("\n========== SUMMARY ==========");
        System.out.println("passed = " + passed);
        System.out.println("total  = " + results.size());
        System.out.println("rate   = " + passed + "/" + results.size());
    }

    private static String shorten(String text) {
        if (text == null) {
            return "";
        }

        String normalized = text.replace("\n", " ");

        if (normalized.length() <= 120) {
            return normalized;
        }

        return normalized.substring(0, 120) + "...";
    }
}
```

---

# 8. 运行

```bash
mvn clean compile
mvn exec:java -Dexec.mainClass="com.ai.rag.refactor.demo.TestGoldenQuery"
```

预期输出：

```text
========== GOLDEN QUERY RESULT ==========

[GQ-001]
question = 什么是信息化？
status   = PASS
answer   = ...

[GQ-002]
question = 国家信息化体系有哪些要素？
status   = PASS

[GQ-003]
question = 信息化和现代信息技术有什么关系？
status   = PASS

========== SUMMARY ==========
passed = 3
total  = 3
rate   = 3/3
```

---

# 9. 如果有 FAIL 怎么办？

先不要慌。

Golden Query 出现 FAIL，可能是好事，因为它暴露了问题。

常见原因有三类：

```text
1. expectedKeywords 写得太苛刻
2. chunk 切分导致关键词分散
3. 检索 topK 太小，没有召回对应 chunk
```

对应处理方式：

```text
expectedKeywords 太苛刻 → 调整测试标准
chunk 切分不合理 → 改 ChunkStrategy
topK 太小 → 调整 RagConfig.topK
```

这就是 Golden Query 的价值：
它让你知道系统改动后有没有退化。

---

# 10. 本课验收标准

四点成立就通过：

```text
1. GoldenQuery 存在
2. GoldenQueryEvaluator 能执行固定问题集
3. 能输出 PASS / FAIL
4. 失败时能看到 missingKeywords
```

---

# 11. 架构意义

现在你的系统已经具备第一版回归测试能力。

之前你只能说：

```text
感觉回答还可以
```

现在你可以说：

```text
这组三个标准问题，当前检索通过率是 3/3
```

这是从“主观体验”进入“工程验证”。

---

# 12. 严格提醒

当前 Golden Query 还是最小雏形。

它还没有：

```text
相似度分数
引用 chunk id
命中排名
答案正确性评测
多轮测试报告
CI 自动执行
```

但它已经完成最重要的第一步：

> 把 RAG 质量变成可以重复验证的测试集。

下一课建议进入：

```text
W2 - Lesson 15：pattern-map.md 模式标注
```

把目前 Java 工程里已经落地的设计模式统一标注出来，完成 W2 收尾。

