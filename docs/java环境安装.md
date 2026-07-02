很好，这一步我们**彻底慢下来**，按“企业级AI系统真实落地”的方式来搭 Ubuntu 24.04 环境。

我会给你：

> 🧠 一份“不会乱、不会跳、一步一步可执行”的安装清单

---

# 🧭 一、我们当前目标（只做这一件事）

在 Ubuntu 24.04 上搭建：

```text id="goal"
Java AI RAG 开发基础环境（企业级）
```

---

# 🧱 二、整体安装分层（非常重要）

我们分 5 层装，不会混：

```text id="layer"
1. 系统基础工具
2. Java环境
3. Docker环境（Milvus / LLM）
4. AI服务（Milvus + Ollama）
5. 开发工具（IDE + Maven）
```

---

# 🧱 三、Step 1：系统基础工具（必须）

请先执行：

```bash id="s1"
sudo apt update && sudo apt upgrade -y
```

安装基础工具：

```bash id="s2"
sudo apt install -y curl wget git unzip build-essential
```

---

# 🧠 验证

```bash id="v1"
git --version
curl --version
```

---

# ☕ 四、Step 2：安装 JDK 21（核心）

## ✔️ 安装 OpenJDK 21

```bash id="j1"
sudo apt install -y openjdk-21-jdk
```

---

## ✔️ 设置默认版本

```bash id="j2"
sudo update-alternatives --config java
```

---

## ✔️ 验证

```bash id="j3"
java -version
```

你应该看到：

```text id="j4"
openjdk 21
```

---

# 🧠 五、Step 3：安装 Maven（构建工具）

```bash id="m1"
sudo apt install -y maven
```

---

## ✔️ 验证

```bash id="m2"
mvn -version
```

---

# 🐳 六、Step 4：安装 Docker（非常关键）

## ✔️ 安装 Docker

```bash id="d1"
sudo apt install -y docker.io docker-compose
```

---

## ✔️ 启动 Docker

```bash id="d2"
sudo systemctl enable docker
sudo systemctl start docker
```

---

## ✔️ 允许非root使用（推荐）

```bash id="d3"
sudo usermod -aG docker $USER
```

👉 执行后需要**重新登录系统**

---

## ✔️ 验证

```bash id="d4"
docker -v
docker ps
```

---

# 🧠 七、Step 5：安装 Milvus（向量数据库）

这是 AI系统核心组件。

---

## ✔️ 创建 docker-compose.yml

```bash id="m3"
mkdir -p ~/ai-stack/milvus
cd ~/ai-stack/milvus
nano docker-compose.yml
```

---

## ✔️ 写入（标准单机版）

```yaml id="m4"
version: '3.5'

services:
  milvus:
    image: milvusdb/milvus:v2.4.0
    container_name: milvus
    ports:
      - "19530:19530"
      - "9091:9091"
    environment:
      ETCD_ENDPOINTS: etcd:2379
      MINIO_ADDRESS: minio:9000
    depends_on:
      - etcd
      - minio

  etcd:
    image: quay.io/coreos/etcd:v3.5.5
    environment:
      - ETCD_AUTO_COMPACTION_MODE=revision
      - ETCD_AUTO_COMPACTION_RETENTION=1000
      - ETCD_QUOTA_BACKEND_BYTES=4294967296

  minio:
    image: minio/minio:latest
    environment:
      MINIO_ACCESS_KEY: minioadmin
      MINIO_SECRET_KEY: minioadmin
    command: minio server /data
```

---

## ✔️ 启动 Milvus

```bash id="m5"
docker compose up -d
```

---

## ✔️ 验证

```bash id="m6"
docker ps
```

---

# 🤖 八、Step 6：安装 Ollama（LLM服务）

---

## ✔️ 安装

```bash id="o1"
curl -fsSL https://ollama.com/install.sh | sh
```

---

## ✔️ 启动模型

```bash id="o2"
ollama run llama3
```

---

## ✔️ 验证

```bash id="o3"
ollama list
```

---

# 🧠 九、Step 7：安装 IDE（开发工具）

## ✔️ 推荐 IntelliJ IDEA

### 安装方式：

```text id="ide1"
https://www.jetbrains.com/idea/download/
```

---

# 🧠 十、最终环境检查清单（必须全部通过）

请你执行：

```bash id="check1"
java -version
mvn -version
docker ps
ollama list
```

---

# 🧠 十一、你现在的“AI系统基础设施”长这样

```text id="arch"
Ubuntu 24.04
   │
   ├── Java 21 (Spring Boot)
   ├── Maven
   ├── Docker
   │     ├── Milvus (vector DB)
   │     ├── etcd
   │     └── minio
   ├── Ollama (LLM)
   └── IDEA (开发)
```

---

# 🚀 十二、下一步（非常关键）

等你环境 OK，我们进入：

# 🧩 Java W1 - Lesson 1（正式开始编码）

第一步我们会做：

```text id="next"
Spring Boot + RAG Facade 架构骨架
```

---

# 🎯 最后一句（架构师提醒）

你现在做的不是“装软件”，而是：

> 🧠 **在搭建一个 AI系统运行底座（AI Infrastructure Layer）**

---

你先按这个清单装，遇到任何一步卡住直接发我，我会帮你**逐条 debug（不跳步）**。

