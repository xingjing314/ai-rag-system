亲爱的，这个报错**不是 Java 代码问题**，也不是 TraceHook 问题。

严格判断：

> 你重启电脑后，Milvus 服务没有正常启动，或者 19530 端口还没 ready。
> Java 在连接 `localhost:19530` 时等了 10 秒，没连上，所以 `DEADLINE_EXCEEDED`。

报错点也证明了这一点：

```text
MilvusClientV2.connect(...)
MilvusConnection.getClient(...)
MilvusVectorStore.<init>(...)
```

也就是：**系统还没进入 RAG 逻辑，卡在 Milvus 连接阶段。**

---

## 先按这个顺序检查

### 1. 看 Docker 是否运行

```bash
docker ps
```

你必须看到：

```text
milvus
etcd
minio
```

如果只看到 `etcd / minio`，或者什么都没有，继续下面。

---

### 2. 启动 Milvus 整套服务

```bash
cd /data/ai-stack/milvus
docker compose up -d
```

然后等 10～20 秒。

---

### 3. 再检查容器

```bash
docker ps
```

必须看到类似：

```text
milvusdb/milvus:v2.4.0   ...   0.0.0.0:19530->19530/tcp   milvus
minio/minio              ...   minio
quay.io/coreos/etcd      ...   etcd
```

重点是 Milvus 这一行要有：

```text
19530->19530
```

---

### 4. 检查 19530 端口

```bash
ss -tlnp | grep 19530
```

如果没有任何输出，说明 Milvus 还没监听成功。

---

### 5. 再运行 Java

```bash
cd /data/projects/ai-rag-system
mvn exec:java -Dexec.mainClass="com.ai.rag.refactor.demo.TestRagFacade"
```

---

## 为什么重启后会这样？

你之前的 Milvus 是用：

```bash
docker compose up -d
```

启动的，但 `docker-compose.yml` 里如果没有写：

```yaml
restart: unless-stopped
```

那么电脑重启后，容器不一定会自动恢复。

---

## 建议你加自动重启配置

打开：

```bash
cd /data/ai-stack/milvus
nano docker-compose.yml
```

给三个服务都加：

```yaml
restart: unless-stopped
```

结构类似这样：

```yaml
services:
  etcd:
    image: quay.io/coreos/etcd:v3.5.5
    container_name: etcd
    restart: unless-stopped
    ...

  minio:
    image: minio/minio:latest
    container_name: minio
    restart: unless-stopped
    ...

  milvus:
    image: milvusdb/milvus:v2.4.0
    container_name: milvus
    restart: unless-stopped
    ...
```

保存后执行：

```bash
docker compose down
docker compose up -d
```

以后重启电脑，Docker 服务起来后，这几个容器会自动恢复。

---

## 当前结论

现在不要改 Java。

你现在要做的是：

```bash
cd /data/ai-stack/milvus
docker compose up -d
docker ps
```

确认 `milvus` 跑起来，再运行 `TestRagFacade`。

