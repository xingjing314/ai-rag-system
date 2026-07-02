进入 **W3 - Lesson 5：API DTO 分层**。

这一课只做一件事：

> 不再让 Controller 直接暴露内部模型 `RagResponse / IngestionResult`，而是建立稳定的 HTTP API 契约。

---

# 1. 当前问题

现在你的 Controller 大概率是这样：

```java
@PostMapping("/ask")
public RagResponse ask(@RequestBody RagAskRequest request) {
    return ragFacade.ask(request.question());
}
```

以及：

```java
@PostMapping("/load")
public IngestionResult load(@RequestBody IngestionLoadRequest request) throws Exception {
    return ingestionPipeline.ingest(request.documentId(), request.path());
}
```

这能跑，但架构上有问题：

```text
Controller 直接暴露内部模型
```

内部模型是给系统内部用的：

```text
RagResponse
RagContext
IngestionResult
```

API DTO 是给外部调用方用的：

```text
RagAskRequest
RagAskResponse
IngestionLoadRequest
IngestionLoadResponse
```

它们职责不同。

---

# 2. 本课目标结构

改造前：

```text
HTTP Client
   ↓
Controller
   ↓
直接返回 RagResponse / IngestionResult
```

改造后：

```text
HTTP Client
   ↓
Controller
   ↓
RagFacade / IngestionPipeline
   ↓
内部模型
   ↓
API DTO
   ↓
HTTP JSON
```

也就是说：

```text
内部模型 ≠ 外部契约
```

---

# 3. 创建 dto 包

在项目根目录执行：

```bash
cd /data/projects/ai-rag-system
mkdir -p src/main/java/com/ai/rag/api/dto
```

---

# 4. 创建 `RagAskRequest.java`

路径：

```text
src/main/java/com/ai/rag/api/dto/RagAskRequest.java
```

代码：

```java
package com.ai.rag.api.dto;

public record RagAskRequest(
        String question
) {
}
```

如果你之前已经在 `com.ai.rag.api` 下建过 `RagAskRequest`，先不用急着删；这一课我们后面会让 Controller 改用新的 `com.ai.rag.api.dto.RagAskRequest`。

---

# 5. 创建 `RagAskResponse.java`

路径：

```text
src/main/java/com/ai/rag/api/dto/RagAskResponse.java
```

代码：

```java
package com.ai.rag.api.dto;

import com.ai.rag.refactor.model.RagResponse;

import java.util.List;

public record RagAskResponse(
        String traceId,
        String question,
        List<String> contexts,
        String answer
) {

    public static RagAskResponse from(RagResponse response) {
        return new RagAskResponse(
                response.context().traceId(),
                response.context().question(),
                response.context().contexts(),
                response.answer()
        );
    }
}
```

注意：这里我**没有返回 prompt**。

原因是：

```text
prompt 是系统内部构造细节
普通 API 不应该默认暴露
```

如果以后要看 prompt，应该做一个 Debug API，而不是在正式问答 API 默认返回。

---

# 6. 创建 `IngestionLoadRequest.java`

路径：

```text
src/main/java/com/ai/rag/api/dto/IngestionLoadRequest.java
```

代码：

```java
package com.ai.rag.api.dto;

public record IngestionLoadRequest(
        String documentId,
        String path
) {
}
```

---

# 7. 创建 `IngestionLoadResponse.java`

路径：

```text
src/main/java/com/ai/rag/api/dto/IngestionLoadResponse.java
```

代码：

```java
package com.ai.rag.api.dto;

import com.ai.rag.refactor.ingestion.IngestionResult;

public record IngestionLoadResponse(
        String documentId,
        String path,
        int chunkCount
) {

    public static IngestionLoadResponse from(IngestionResult result) {
        return new IngestionLoadResponse(
                result.documentId(),
                result.path(),
                result.chunkCount()
        );
    }
}
```

---

# 8. 修改 `RagController.java`

路径：

```text
src/main/java/com/ai/rag/api/RagController.java
```

改成：

```java
package com.ai.rag.api;

import com.ai.rag.api.dto.RagAskRequest;
import com.ai.rag.api.dto.RagAskResponse;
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
    public RagAskResponse ask(@RequestBody RagAskRequest request) {

        if (request.question() == null || request.question().isBlank()) {
            throw new IllegalArgumentException("question must not be blank");
        }

        RagResponse response = ragFacade.ask(request.question());

        return RagAskResponse.from(response);
    }
}
```

现在 Controller 的职责变成：

```text
HTTP Request DTO
   ↓
调用内部服务
   ↓
内部模型
   ↓
HTTP Response DTO
```

---

# 9. 修改 `IngestionController.java`

路径：

```text
src/main/java/com/ai/rag/api/IngestionController.java
```

改成：

```java
package com.ai.rag.api;

import com.ai.rag.api.dto.IngestionLoadRequest;
import com.ai.rag.api.dto.IngestionLoadResponse;
import com.ai.rag.refactor.ingestion.IngestionPipeline;
import com.ai.rag.refactor.ingestion.IngestionResult;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ingestion")
public class IngestionController {

    private final IngestionPipeline ingestionPipeline;

    public IngestionController(IngestionPipeline ingestionPipeline) {
        this.ingestionPipeline = ingestionPipeline;
    }

    @PostMapping("/load")
    public IngestionLoadResponse load(@RequestBody IngestionLoadRequest request) throws Exception {

        if (request.documentId() == null || request.documentId().isBlank()) {
            throw new IllegalArgumentException("documentId must not be blank");
        }

        if (request.path() == null || request.path().isBlank()) {
            throw new IllegalArgumentException("path must not be blank");
        }

        IngestionResult result = ingestionPipeline.ingest(
                request.documentId(),
                request.path()
        );

        return IngestionLoadResponse.from(result);
    }
}
```

---

# 10. 运行

先重新启动 Spring Boot：

```bash
mvn spring-boot:run
```

---

# 11. 测试问答 API

新开终端：

```bash
curl -X POST http://localhost:8080/api/rag/ask \
  -H "Content-Type: application/json" \
  -d '{"question":"什么是信息化？"}' | jq
```

预期返回结构从之前的：

```json
{
  "context": {
    "traceId": "...",
    "question": "...",
    "contexts": [...],
    "prompt": "..."
  },
  "answer": "..."
}
```

变成：

```json
{
  "traceId": "...",
  "question": "什么是信息化？",
  "contexts": [
    "..."
  ],
  "answer": "..."
}
```

注意：`prompt` 不再暴露。

---

# 12. 测试入库 API

```bash
curl -X POST http://localhost:8080/api/ingestion/load \
  -H "Content-Type: application/json" \
  -d '{"documentId":"informationization_api_dto_v1","path":"docs/informationization.md"}' | jq
```

预期：

```json
{
  "documentId": "informationization_api_dto_v1",
  "path": "docs/informationization.md",
  "chunkCount": 8
}
```

---

# 13. 本课验收标准

这四点成立就通过：

```text
1. api/dto 包存在
2. RagController 不再直接返回 RagResponse
3. IngestionController 不再直接返回 IngestionResult
4. curl 返回的是 API DTO 结构
```

---

# 14. 架构意义

这一课对应的是 **API 契约分层**。

现在你的系统分成了三类模型：

```text
内部运行模型：
RagContext
RagResponse
IngestionResult

HTTP 请求 DTO：
RagAskRequest
IngestionLoadRequest

HTTP 响应 DTO：
RagAskResponse
IngestionLoadResponse
```

这很重要。

因为以后内部结构可能变化，比如：

```text
RagContext 里增加 prompt
RagContext 里增加 trace events
RagResponse 里增加 token usage
IngestionResult 里增加 failedChunks
```

但外部 API 不一定要跟着变。

这就是：

```text
内部可演进
外部契约稳定
```

---

# 15. 严格提醒

你现在旧的这两个类如果还存在：

```text
src/main/java/com/ai/rag/api/RagAskRequest.java
src/main/java/com/ai/rag/api/IngestionLoadRequest.java
```

可以暂时保留，不影响编译，因为包名不同。

但从工程整洁角度，确认 Controller 已经引用新包后，可以删除旧文件：

```bash
rm src/main/java/com/ai/rag/api/RagAskRequest.java
rm src/main/java/com/ai/rag/api/IngestionLoadRequest.java
```

删除前先确认 Controller import 的是：

```java
import com.ai.rag.api.dto.RagAskRequest;
import com.ai.rag.api.dto.IngestionLoadRequest;
```

下一课进入：

```text
W3 - Lesson 6：统一异常处理
```

