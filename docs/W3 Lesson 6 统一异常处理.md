进入 **W3 - Lesson 6：统一异常处理**

这一课只做一件事：

> 不再让 Controller 把 Java 异常栈直接暴露给 HTTP 调用方，而是统一返回结构化错误响应。

---

# 1. 当前问题

你现在 Controller 里有这种代码：

```java
if (request.question() == null || request.question().isBlank()) {
    throw new IllegalArgumentException("question must not be blank");
}
```

还有入库接口可能出现：

```text
文件不存在
Milvus 没启动
Ollama 没启动
embedding failed
LLM generate failed
```

如果没有统一异常处理，Spring Boot 默认会返回一大段不稳定的错误信息。

这不符合后端工程标准。

---

# 2. 本课目标结构

我们要新增：

```text
api/error/
├── ApiErrorResponse.java
├── ErrorType.java
└── GlobalExceptionHandler.java
```

最终错误响应统一变成：

```json
{
  "success": false,
  "errorType": "VALIDATION_ERROR",
  "message": "question must not be blank",
  "path": "/api/rag/ask",
  "timestamp": "2026-07-02T12:30:00"
}
```

---

# 3. 创建 error 包

```bash
cd /data/projects/ai-rag-system
mkdir -p src/main/java/com/ai/rag/api/error
```

---

# 4. 创建 `ErrorType.java`

路径：

```text
src/main/java/com/ai/rag/api/error/ErrorType.java
```

代码：

```java
package com.ai.rag.api.error;

public enum ErrorType {

    VALIDATION_ERROR,
    FILE_NOT_FOUND,
    EXTERNAL_SERVICE_ERROR,
    INTERNAL_ERROR
}
```

先保留四类，不要过早复杂化。

---

# 5. 创建 `ApiErrorResponse.java`

路径：

```text
src/main/java/com/ai/rag/api/error/ApiErrorResponse.java
```

代码：

```java
package com.ai.rag.api.error;

import java.time.LocalDateTime;

public record ApiErrorResponse(
        boolean success,
        ErrorType errorType,
        String message,
        String path,
        LocalDateTime timestamp
) {

    public static ApiErrorResponse fail(
            ErrorType errorType,
            String message,
            String path
    ) {
        return new ApiErrorResponse(
                false,
                errorType,
                message,
                path,
                LocalDateTime.now()
        );
    }
}
```

这里的 `success=false` 是为了让前端或调用方快速判断请求失败。

---

# 6. 创建 `GlobalExceptionHandler.java`

路径：

```text
src/main/java/com/ai/rag/api/error/GlobalExceptionHandler.java
```

代码：

```java
package com.ai.rag.api.error;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.nio.file.NoSuchFileException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiErrorResponse> handleIllegalArgument(
            IllegalArgumentException ex,
            HttpServletRequest request
    ) {
        ApiErrorResponse response = ApiErrorResponse.fail(
                ErrorType.VALIDATION_ERROR,
                ex.getMessage(),
                request.getRequestURI()
        );

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(response);
    }

    @ExceptionHandler(NoSuchFileException.class)
    public ResponseEntity<ApiErrorResponse> handleNoSuchFile(
            NoSuchFileException ex,
            HttpServletRequest request
    ) {
        ApiErrorResponse response = ApiErrorResponse.fail(
                ErrorType.FILE_NOT_FOUND,
                "file not found: " + ex.getFile(),
                request.getRequestURI()
        );

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(response);
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ApiErrorResponse> handleRuntimeException(
            RuntimeException ex,
            HttpServletRequest request
    ) {
        ErrorType errorType = classifyRuntimeException(ex);

        ApiErrorResponse response = ApiErrorResponse.fail(
                errorType,
                ex.getMessage(),
                request.getRequestURI()
        );

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleException(
            Exception ex,
            HttpServletRequest request
    ) {
        ApiErrorResponse response = ApiErrorResponse.fail(
                ErrorType.INTERNAL_ERROR,
                ex.getMessage(),
                request.getRequestURI()
        );

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(response);
    }

    private ErrorType classifyRuntimeException(RuntimeException ex) {
        String message = ex.getMessage();

        if (message == null) {
            return ErrorType.INTERNAL_ERROR;
        }

        String lower = message.toLowerCase();

        if (lower.contains("ollama")
                || lower.contains("embedding")
                || lower.contains("llm")
                || lower.contains("milvus")
                || lower.contains("grpc")) {
            return ErrorType.EXTERNAL_SERVICE_ERROR;
        }

        return ErrorType.INTERNAL_ERROR;
    }
}
```

---

# 7. 为什么 Controller 不自己 try-catch？

不推荐这样写：

```java
try {
    return ragFacade.ask(question);
} catch (Exception e) {
    ...
}
```

因为这样每个 Controller 都会重复写异常处理逻辑。

正确结构是：

```text
Controller
   ↓
正常抛异常
   ↓
GlobalExceptionHandler
   ↓
统一错误响应
```

Controller 只负责 HTTP 输入输出，不负责错误格式化。

---

# 8. 运行 Spring Boot

```bash
mvn spring-boot:run
```

---

# 9. 测试 1：空问题

```bash
curl -X POST http://localhost:8080/api/rag/ask \
  -H "Content-Type: application/json" \
  -d '{"question":""}' | jq
```

预期返回：

```json
{
  "success": false,
  "errorType": "VALIDATION_ERROR",
  "message": "question must not be blank",
  "path": "/api/rag/ask",
  "timestamp": "..."
}
```

---

# 10. 测试 2：不存在的文件

```bash
curl -X POST http://localhost:8080/api/ingestion/load \
  -H "Content-Type: application/json" \
  -d '{"documentId":"bad_doc","path":"docs/not_exists.md"}' | jq
```

预期返回：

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

# 11. 本课验收标准

这四点成立就通过：

```text
1. ApiErrorResponse 存在
2. GlobalExceptionHandler 存在
3. 空 question 返回 400 + VALIDATION_ERROR
4. 不存在文件返回 404 + FILE_NOT_FOUND
```

---

# 12. 架构意义

这一课对应的是 **异常边界设计**。

之前：

```text
底层异常
   ↓
直接暴露给 HTTP 调用方
```

现在：

```text
底层异常
   ↓
GlobalExceptionHandler
   ↓
标准 API 错误响应
```

你的系统从“能用”进一步变成了“接口行为稳定”。

下一课进入：

```text
W3 - Lesson 7：curl / API 验证总测试
```

