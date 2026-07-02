进入 **W3 - Lesson 12：环境启动检查清单**

这一课不写 Java 业务代码。
目标只有一个：

> 把每次启动项目之前需要检查的环境，整理成一份固定清单，避免因为 Milvus / Ollama / 模型 / 端口没启动导致误判 Java 代码出错。

---

# 1. 为什么需要环境启动检查清单？

你这个项目现在已经不是单纯 Java 程序了，它依赖多个外部服务：

```text
Spring Boot
Ollama
bge-m3
gpt-oss:20b
Milvus
etcd
minio
Docker
docs/informationization.md
```

所以以后如果报错，不能第一反应就是：

```text
是不是 Java 代码错了？
```

而应该先按固定顺序检查：

```text
Docker 是否运行
Milvus 是否运行
Ollama 是否运行
模型是否存在
Spring Boot 是否启动
API 是否可访问
```

这就是工程化习惯。

---

# 2. 创建环境检查文档

在项目根目录执行：

```bash
cd /data/projects/ai-rag-system
mkdir -p docs
nano docs/env-startup-checklist.md
```

写入下面内容：

````md
# 环境启动检查清单

## 1. 当前项目依赖

本项目运行前需要确认以下组件正常：

- Docker
- Milvus
- etcd
- MinIO
- Ollama
- bge-m3 embedding model
- gpt-oss:20b LLM model
- Spring Boot
- docs/informationization.md 测试文档

---

## 2. 启动顺序

推荐启动顺序：

```text
1. 启动 Docker
2. 启动 Milvus / etcd / MinIO
3. 检查 Ollama
4. 检查模型
5. 编译 Java 项目
6. 启动 Spring Boot
7. 测试 API
````

---

## 3. 检查 Docker

```bash
docker -v
docker ps
```

正常情况：

```text
Docker version ...
```

如果 `docker ps` 正常输出容器列表，说明 Docker 服务可用。

---

## 4. 启动 Milvus

```bash
cd /data/ai-stack/milvus
docker compose up -d
```

检查容器：

```bash
docker ps
```

需要看到：

```text
milvus
etcd
minio
```

如果没有看到 `milvus`，说明向量数据库没有启动。

---

## 5. 检查 Milvus 端口

```bash
ss -tlnp | grep 19530
```

正常情况能看到 `19530` 端口监听。

如果没有输出，说明 Milvus 还没有 ready。

---

## 6. 检查 Ollama

```bash
ollama list
```

需要看到：

```text
bge-m3
gpt-oss:20b
```

如果缺少模型：

```bash
ollama pull bge-m3
ollama pull gpt-oss:20b
```

---

## 7. 检查测试文档

项目根目录下应该存在：

```text
docs/informationization.md
```

检查：

```bash
ls -lh docs/informationization.md
```

如果不存在，入库 API 会返回 404。

---

## 8. 编译项目

```bash
cd /data/projects/ai-rag-system
mvn clean compile
```

如果需要验证测试代码：

```bash
mvn test-compile
```

---

## 9. 启动 Spring Boot

```bash
mvn spring-boot:run
```

正常情况会看到：

```text
Tomcat started on port 8080
Started Application
```

---

## 10. 测试 RAG 问答 API

```bash
curl -s -o /tmp/rag_ask.json -w "%{http_code}\n" \
  -X POST http://localhost:8080/api/rag/ask \
  -H "Content-Type: application/json" \
  -d '{"question":"什么是信息化？"}'

cat /tmp/rag_ask.json | jq
```

预期状态码：

```text
200
```

响应中应该包含：

```text
traceId
question
contexts
answer
```

---

## 11. 测试入库 API

不要重复使用固定 documentId，推荐使用时间戳：

```bash
DOC_ID="api_test_$(date +%s)"

curl -s -o /tmp/ingestion_load.json -w "%{http_code}\n" \
  -X POST http://localhost:8080/api/ingestion/load \
  -H "Content-Type: application/json" \
  -d "{\"documentId\":\"$DOC_ID\",\"path\":\"docs/informationization.md\"}"

cat /tmp/ingestion_load.json | jq
```

预期状态码：

```text
200
```

响应中应该包含：

```text
documentId
path
chunkCount
```

---

## 12. 测试错误响应

### 12.1 空 question

```bash
curl -s -o /tmp/rag_bad_request.json -w "%{http_code}\n" \
  -X POST http://localhost:8080/api/rag/ask \
  -H "Content-Type: application/json" \
  -d '{"question":""}'

cat /tmp/rag_bad_request.json | jq
```

预期状态码：

```text
400
```

预期 errorType：

```text
VALIDATION_ERROR
```

---

### 12.2 文件不存在

```bash
curl -s -o /tmp/ingestion_not_found.json -w "%{http_code}\n" \
  -X POST http://localhost:8080/api/ingestion/load \
  -H "Content-Type: application/json" \
  -d '{"documentId":"bad_doc","path":"docs/not_exists.md"}'

cat /tmp/ingestion_not_found.json | jq
```

预期状态码：

```text
404
```

预期 errorType：

```text
FILE_NOT_FOUND
```

---

## 13. 常见问题定位

### 13.1 Milvus 连接超时

典型报错：

```text
DEADLINE_EXCEEDED
waiting_for_connection
```

优先检查：

```bash
cd /data/ai-stack/milvus
docker compose up -d
docker ps
ss -tlnp | grep 19530
```

---

### 13.2 Ollama Embedding 失败

典型报错：

```text
Embedding failed
Ollama embedding request failed
```

优先检查：

```bash
ollama list
```

确认：

```text
bge-m3
```

存在。

---

### 13.3 LLM 生成失败

典型报错：

```text
LLM generate failed
Ollama generate failed
```

优先检查：

```bash
ollama list
```

确认：

```text
gpt-oss:20b
```

存在。

---

### 13.4 文件不存在

典型错误：

```text
FILE_NOT_FOUND
```

检查：

```bash
ls -lh docs/informationization.md
```

---

### 13.5 端口 8080 被占用

检查：

```bash
ss -tlnp | grep 8080
```

如果已有 Spring Boot 进程在运行，先停止原进程，或者修改：

```text
src/main/resources/application.yml
```

中的：

```yaml
server:
  port: 8080
```

---

## 14. 最小启动命令汇总

```bash
cd /data/ai-stack/milvus
docker compose up -d

docker ps
ollama list

cd /data/projects/ai-rag-system
mvn clean compile
mvn spring-boot:run
```

新终端测试：

```bash
curl -s -X POST http://localhost:8080/api/rag/ask \
  -H "Content-Type: application/json" \
  -d '{"question":"什么是信息化？"}' | jq
```

---

## 15. 当前结论

每次启动项目前，先检查外部环境，再判断 Java 代码问题。

推荐排查顺序：

```text
Docker
  ↓
Milvus
  ↓
Ollama
  ↓
模型
  ↓
测试文档
  ↓
Spring Boot
  ↓
API
```

````

---

# 3. 检查文档

执行：

```bash
head -40 docs/env-startup-checklist.md
````

确认能看到：

```text
# 环境启动检查清单
```

---

# 4. 可选：创建一键检查脚本

这一步是可选的，但很实用。

创建脚本目录：

```bash
mkdir -p scripts
nano scripts/check-env.sh
```

写入：

```bash
#!/usr/bin/env bash

echo "========== Docker =========="
docker -v || exit 1
docker ps

echo
echo "========== Milvus Port =========="
if ss -tlnp | grep -q 19530; then
  echo "Milvus port 19530 is listening."
else
  echo "Milvus port 19530 is NOT listening."
fi

echo
echo "========== Ollama Models =========="
ollama list

echo
echo "========== Required Models =========="
if ollama list | grep -q "bge-m3"; then
  echo "bge-m3 found."
else
  echo "bge-m3 NOT found."
fi

if ollama list | grep -q "gpt-oss:20b"; then
  echo "gpt-oss:20b found."
else
  echo "gpt-oss:20b NOT found."
fi

echo
echo "========== Test Document =========="
if [ -f "docs/informationization.md" ]; then
  echo "docs/informationization.md found."
else
  echo "docs/informationization.md NOT found."
fi

echo
echo "========== Maven =========="
mvn -version

echo
echo "========== Done =========="
```

授权执行：

```bash
chmod +x scripts/check-env.sh
```

运行：

```bash
./scripts/check-env.sh
```

---

# 5. 本课验收标准

这四点成立就通过：

```text
1. docs/env-startup-checklist.md 已创建
2. 文档中包含 Docker / Milvus / Ollama / 模型 / Spring Boot / API 检查步骤
3. 能按照清单完成一次启动前检查
4. 可选 scripts/check-env.sh 能正常运行
```

---

# 6. 本课结论

现在你已经有了固定的环境排查顺序：

```text
先环境
再服务
再接口
最后才怀疑代码
```

这是真实工程里非常重要的习惯。

下一课进入：

```text
W3 - Lesson 13：W1-W3 总结：Java RAG 工程版最终架构图
```

