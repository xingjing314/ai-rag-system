进入 **W3 - Lesson 3：RAG 问答 API**

这一课只做一件事：

> 把已经装配好的 `RagFacade Bean` 暴露成 HTTP 接口：
> `POST /api/rag/ask`

这一课先不做完整 API DTO 分层，下一课或 Lesson 5 再收敛 DTO。现在先完成：

```text
HTTP 请求
   ↓
RagController
   ↓
RagFacade.ask(question)
   ↓
RagResponse
   ↓
HTTP JSON 响应
```

---

# 1. 当前前提

上一课你已经完成：

```text
RagFacade Bean ✔
IngestionPipeline Bean ✔
RagProperties ✔
RagBeanConfig ✔
```

所以 Controller 里不应该再写：

```java
new RagBuilder().build()
```

而应该直接注入：

```java
private final RagFacade ragFacade;
```

---

# 2. 创建 api 包

在项目根目录执行：

```bash
cd /data/projects/ai-rag-system
mkdir -p src/main/java/com/ai/rag/api
```

---

# 3. 创建请求对象 `RagAskRequest`

路径：

```text
src/main/java/com/ai/rag/api/RagAskRequest.java
```

代码：

```java
package com.ai.rag.api;

public record RagAskRequest(
        String question
) {
}
```

它对应前端或 curl 发来的 JSON：

```json
{
  "question": "什么是信息化？"
}
```

---

# 4. 创建 `RagController`

路径：

```text
src/main/java/com/ai/rag/api/RagController.java
```

代码：

```java
package com.ai.rag.api;

import com.ai.rag.refactor.facade.RagFacade;
import com.ai.rag.refactor.model.RagResponse;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/rag")
public class RagController {

    private final RagFacade ragFacade;

    public RagController(RagFacade ragFacade) {
        this.ragFacade = ragFacade;
    }

    @PostMapping("/ask")
    public RagResponse ask(@RequestBody RagAskRequest request) {

        if (request.question() == null || request.question().isBlank()) {
            throw new IllegalArgumentException("question must not be blank");
        }

        return ragFacade.ask(request.question());
    }
}
```

---

# 5. 这段代码的职责边界

## `RagController` 负责什么？

它只负责：

```text
接收 HTTP 请求
取出 question
调用 RagFacade
返回 RagResponse
```

---

## 它不负责什么？

它不负责：

```text
Embedding
Milvus 检索
Prompt 构造
LLM 调用
Trace
Builder 组装
```

这些都已经在前面的架构层里完成。

所以当前结构是：

```text
RagController
   ↓
RagFacade
   ↓
RagPipeline
   ↓
Retriever / PromptService / LlmService
```

这就是正确分层。

---

# 6. 启动 Spring Boot

在项目根目录运行：

```bash
mvn spring-boot:run
```

如果正常，你应该看到类似：

```text
Tomcat started on port 8080
Started Application
```

启动前确认：

```bash
docker ps
ollama list
```

至少要保证：

```text
Milvus 正常运行
Ollama 正常运行
bge-m3 存在
gpt-oss:20b 存在
```

---

# 7. 用 curl 测试接口

新开一个终端，执行：

```bash
curl -X POST http://localhost:8080/api/rag/ask \
  -H "Content-Type: application/json" \
  -d '{"question":"什么是信息化？"}'
```

如果返回内容很长，可以用：

```bash
curl -X POST http://localhost:8080/api/rag/ask \
  -H "Content-Type: application/json" \
  -d '{"question":"什么是信息化？"}' | jq
```

如果你没有 `jq`，可以先安装：

```bash
sudo apt install jq
```

---

# 8. 预期返回结构

现在因为我们直接返回 `RagResponse`，所以大概会是：

```json
{
  "context": {
    "traceId": "...",
    "question": "什么是信息化？",
    "contexts": [
      "...",
      "..."
    ],
    "prompt": "..."
  },
  "answer": "信息化是指..."
}
```

这说明：

```text
HTTP API → RagFacade → RagPipeline → Milvus → LLM → JSON
```

已经打通。

---

# 9. 本课验收标准

这四点成立就通过：

```text
1. RagController 存在
2. POST /api/rag/ask 可以访问
3. Controller 中没有 new RagBuilder()
4. curl 能返回 traceId / question / contexts / prompt / answer
```

---

# 10. 严格提醒

当前返回的是内部模型：

```text
RagResponse
RagContext
```

这在教学阶段可以。

但企业项目里，Controller 不应该长期直接暴露内部模型。后面我们会做：

```text
W3 - Lesson 5：API DTO 分层
```

到时候会改成：

```text
RagAskRequest
RagAskResponse
```

现在先不要提前复杂化。

---

# 11. 当前架构变化

之前：

```text
TestRagFacade.main()
   ↓
RagFacade.ask()
```

现在：

```text
HTTP Client / curl
   ↓
RagController
   ↓
RagFacade.ask()
```

这一步非常关键。

你的 Java RAG 系统已经从：

```text
只能在 main 方法里跑
```

升级成：

```text
可以被外部系统通过 HTTP 调用
```

下一课建议进入：

```text
W3 - Lesson 4：入库 API
```

也就是创建：

```text
POST /api/ingestion/load
```

