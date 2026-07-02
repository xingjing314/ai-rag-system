进入 **W3 - Lesson 4：入库 API**

这一课只做一件事：

> 把已经装配成 Spring Bean 的 `IngestionPipeline` 暴露成 HTTP 接口：
> `POST /api/ingestion/load`

现在你的系统已经有两条主链路：

```text
问答链路：
/api/rag/ask
   ↓
RagFacade
   ↓
RagPipeline

入库链路：
/api/ingestion/load
   ↓
IngestionPipeline
   ↓
DocumentLoader
   ↓
ChunkStrategy
   ↓
EmbeddingService
   ↓
VectorStore
```

---

# 1. 本课目标

我们要实现这个接口：

```text
POST /api/ingestion/load
```

请求：

```json
{
  "documentId": "informationization_api_v1",
  "path": "docs/informationization.md"
}
```

返回：

```json
{
  "documentId": "informationization_api_v1",
  "path": "docs/informationization.md",
  "chunkCount": 8
}
```

注意：这节课不是文件上传。
现在是让服务读取服务器本地已有文件路径：

```text
docs/informationization.md
```

文件上传以后再讲。

---

# 2. 创建请求对象 `IngestionLoadRequest`

路径：

```text
src/main/java/com/ai/rag/api/IngestionLoadRequest.java
```

代码：

```java
package com.ai.rag.api;

public record IngestionLoadRequest(
        String documentId,
        String path
) {
}
```

它对应 HTTP 请求体：

```json
{
  "documentId": "informationization_api_v1",
  "path": "docs/informationization.md"
}
```

---

# 3. 创建 `IngestionController`

路径：

```text
src/main/java/com/ai/rag/api/IngestionController.java
```

代码：

```java
package com.ai.rag.api;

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
    public IngestionResult load(@RequestBody IngestionLoadRequest request) throws Exception {

        if (request.documentId() == null || request.documentId().isBlank()) {
            throw new IllegalArgumentException("documentId must not be blank");
        }

        if (request.path() == null || request.path().isBlank()) {
            throw new IllegalArgumentException("path must not be blank");
        }

        return ingestionPipeline.ingest(
                request.documentId(),
                request.path()
        );
    }
}
```

---

# 4. 这段代码的职责边界

`IngestionController` 只负责：

```text
接收 HTTP 请求
校验 documentId / path
调用 IngestionPipeline
返回 IngestionResult
```

它不负责：

```text
读取文件
切 chunk
调用 embedding
写 Milvus
决定 chunk 策略
决定模型
```

这些都在前面的架构层里。

所以结构是正确的：

```text
IngestionController
   ↓
IngestionPipeline
   ↓
DocumentLoader / ChunkStrategy / EmbeddingService / VectorStore
```

---

# 5. 启动 Spring Boot

如果之前的服务还在运行，先按：

```text
Ctrl + C
```

然后重新启动：

```bash
mvn spring-boot:run
```

确认看到：

```text
Tomcat started on port 8080
Started Application
```

同时确保：

```bash
docker ps
ollama list
```

Milvus 和 Ollama 都正常。

---

# 6. 用 curl 测试入库 API

新开一个终端，执行：

```bash
curl -X POST http://localhost:8080/api/ingestion/load \
  -H "Content-Type: application/json" \
  -d '{"documentId":"informationization_api_v1","path":"docs/informationization.md"}'
```

如果装了 `jq`，可以这样看得更清楚：

```bash
curl -X POST http://localhost:8080/api/ingestion/load \
  -H "Content-Type: application/json" \
  -d '{"documentId":"informationization_api_v1","path":"docs/informationization.md"}' | jq
```

预期返回类似：

```json
{
  "documentId": "informationization_api_v1",
  "path": "docs/informationization.md",
  "chunkCount": 8
}
```

---

# 7. 严格提醒：不要重复使用同一个 documentId

现在你的 chunkId 规则是：

```text
documentId + "_chunk_" + index
```

所以这次请求会插入：

```text
informationization_api_v1_chunk_0
informationization_api_v1_chunk_1
...
```

如果你再次用同一个：

```json
{
  "documentId": "informationization_api_v1"
}
```

可能会主键冲突或产生不可预期行为。

如果要重复测试，改成：

```bash
curl -X POST http://localhost:8080/api/ingestion/load \
  -H "Content-Type: application/json" \
  -d '{"documentId":"informationization_api_v2","path":"docs/informationization.md"}' | jq
```

后面我们会专门处理：

```text
幂等入库
delete by documentId
upsert
content hash id
```

现在先不展开。

---

# 8. 再测试问答 API

入库完成后，再测试：

```bash
curl -X POST http://localhost:8080/api/rag/ask \
  -H "Content-Type: application/json" \
  -d '{"question":"什么是信息化？"}' | jq
```

如果能返回：

```json
{
  "context": {
    "traceId": "...",
    "question": "什么是信息化？",
    "contexts": [...]
  },
  "answer": "..."
}
```

说明：

```text
入库 API 可用
问答 API 可用
Milvus 检索链路仍然正常
```

---

# 9. 本课验收标准

这四点成立就通过：

```text
1. IngestionLoadRequest 存在
2. IngestionController 存在
3. POST /api/ingestion/load 可以调用
4. 返回 documentId / path / chunkCount
```

---

# 10. 当前架构变化

之前：

```text
TestIngestionPipeline.main()
   ↓
IngestionPipeline.ingest()
```

现在：

```text
HTTP Client / curl
   ↓
IngestionController
   ↓
IngestionPipeline.ingest()
```

你的系统现在已经具备两个 HTTP 能力：

```text
POST /api/rag/ask
POST /api/ingestion/load
```

这说明 Java RAG 系统已经从本地 main 测试，升级成了一个可以被外部调用的后端服务。

下一课进入：

```text
W3 - Lesson 5：API DTO 分层
```

也就是不要让 Controller 长期直接暴露内部模型 `RagResponse / IngestionResult`，而是建立稳定的 API 契约。

