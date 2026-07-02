进入 **W3 - Lesson 7：curl / API 验证总测试**

这一课不写新 Java 代码。
目标只有一个：

> 用 curl 把当前 Spring Boot RAG 服务的核心能力完整验收一遍。

我们要验证四类能力：

```text
1. RAG 问答 API 正常
2. 入库 API 正常
3. 参数错误能返回 400
4. 文件不存在能返回 404
```

---

# 1. 先确认外部依赖

先开一个终端，确认 Milvus 和 Ollama 都正常。

```bash
docker ps
```

你要能看到：

```text
milvus
etcd
minio
```

再确认 Ollama：

```bash
ollama list
```

要能看到：

```text
bge-m3
gpt-oss:20b
```

---

# 2. 启动 Spring Boot

进入项目目录：

```bash
cd /data/projects/ai-rag-system
```

启动服务：

```bash
mvn spring-boot:run
```

看到类似下面内容即可：

```text
Tomcat started on port 8080
Started Application
```

这个终端保持不要关。

---

# 3. 测试 1：RAG 问答 API

新开一个终端，执行：

```bash
curl -s -o /tmp/rag_ask.json -w "%{http_code}\n" \
  -X POST http://localhost:8080/api/rag/ask \
  -H "Content-Type: application/json" \
  -d '{"question":"什么是信息化？"}'

cat /tmp/rag_ask.json | jq
```

预期第一行状态码：

```text
200
```

预期 JSON 结构类似：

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

这里重点看四个字段是否存在：

```text
traceId
question
contexts
answer
```

---

# 4. 测试 2：入库 API

注意：`documentId` 不要重复使用。我们用时间戳生成一个新的。

```bash
DOC_ID="api_test_$(date +%s)"

curl -s -o /tmp/ingestion_load.json -w "%{http_code}\n" \
  -X POST http://localhost:8080/api/ingestion/load \
  -H "Content-Type: application/json" \
  -d "{\"documentId\":\"$DOC_ID\",\"path\":\"docs/informationization.md\"}"

cat /tmp/ingestion_load.json | jq
```

预期第一行状态码：

```text
200
```

预期 JSON：

```json
{
  "documentId": "api_test_...",
  "path": "docs/informationization.md",
  "chunkCount": 8
}
```

`chunkCount` 具体数字取决于你的 `MarkdownChunkStrategy(maxChars=300)` 切出来多少块，不要求一定是 8，只要是正数即可。

---

# 5. 测试 3：空 question 返回 400

```bash
curl -s -o /tmp/rag_bad_request.json -w "%{http_code}\n" \
  -X POST http://localhost:8080/api/rag/ask \
  -H "Content-Type: application/json" \
  -d '{"question":""}'

cat /tmp/rag_bad_request.json | jq
```

预期第一行：

```text
400
```

预期 JSON：

```json
{
  "success": false,
  "errorType": "VALIDATION_ERROR",
  "message": "question must not be blank",
  "path": "/api/rag/ask",
  "timestamp": "..."
}
```

这说明：

```text
Controller 校验生效
GlobalExceptionHandler 生效
HTTP 状态码正确
```

---

# 6. 测试 4：不存在文件返回 404

```bash
curl -s -o /tmp/ingestion_not_found.json -w "%{http_code}\n" \
  -X POST http://localhost:8080/api/ingestion/load \
  -H "Content-Type: application/json" \
  -d '{"documentId":"bad_doc","path":"docs/not_exists.md"}'

cat /tmp/ingestion_not_found.json | jq
```

预期第一行：

```text
404
```

预期 JSON：

```json
{
  "success": false,
  "errorType": "FILE_NOT_FOUND",
  "message": "file not found: docs/not_exists.md",
  "path": "/api/ingestion/load",
  "timestamp": "..."
}
```

---

# 7. 测试 5：入库后再次问答

这个测试是为了确认：

```text
入库 API 之后，问答 API 仍然正常
```

执行：

```bash
curl -s -o /tmp/rag_ask_after_ingestion.json -w "%{http_code}\n" \
  -X POST http://localhost:8080/api/rag/ask \
  -H "Content-Type: application/json" \
  -d '{"question":"国家信息化体系有哪些要素？"}'

cat /tmp/rag_ask_after_ingestion.json | jq
```

预期状态码：

```text
200
```

预期返回里：

```text
contexts 非空
answer 非空
```

---

# 8. 本课验收清单

你按下面这个表检查即可：

| 测试项        | 接口                    | 预期状态码 | 是否通过 |
| ---------- | --------------------- | ----: | ---- |
| 正常问答       | `/api/rag/ask`        |   200 | 待确认  |
| 正常入库       | `/api/ingestion/load` |   200 | 待确认  |
| 空 question | `/api/rag/ask`        |   400 | 待确认  |
| 文件不存在      | `/api/ingestion/load` |   404 | 待确认  |
| 入库后问答      | `/api/rag/ask`        |   200 | 待确认  |

---

# 9. 架构意义

到这一课，你验证的不是“curl 会不会用”。

你验证的是整条 Spring Boot RAG 服务链路：

```text
HTTP Client
   ↓
Controller
   ↓
DTO
   ↓
Facade / Pipeline
   ↓
Retriever / IngestionPipeline
   ↓
Ollama / Milvus
   ↓
统一返回
```

并且你还验证了异常链路：

```text
错误输入 / 外部失败
   ↓
Exception
   ↓
GlobalExceptionHandler
   ↓
标准错误 JSON
```

这说明你的系统已经从：

```text
main 方法可运行
```

升级到：

```text
HTTP API 可调用、可验证、可错误治理
```

下一课进入：

```text
W3 - Lesson 8：Spring Boot RAG 架构总结
```

