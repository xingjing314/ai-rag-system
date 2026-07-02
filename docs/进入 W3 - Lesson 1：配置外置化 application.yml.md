进入 **W3 - Lesson 1：配置外置化 `application.yml`**。

这一课只做一件事：

> 把 `RagConfig.defaultConfig()` 里的参数，迁移到 Spring Boot 的 `application.yml`，并验证 Java 能正确读取。

这一课**不接 Controller**，**不改 RagPipeline**，**不改 RagFacade**。
先只解决配置来源问题。

---

# 1. 当前问题

你现在的配置在 Java 代码里：

```java
public static RagConfig defaultConfig() {
    return new RagConfig(
            3,
            "http://localhost:11434/api/embeddings",
            "bge-m3",
            "http://localhost:11434/api/generate",
            "gpt-oss:20b"
    );
}
```

这能跑，但不是工程化做法。

问题是：

```text
配置写死在 Java 类里
```

以后换环境会很麻烦：

```text
本地 Ollama
测试环境 Ollama
生产环境 LLM 服务
不同模型
不同 topK
```

所以 W3 第一步必须做：

```text
Java 硬编码配置
   ↓
application.yml 外置配置
```

---

# 2. 新增 application.yml

路径：

```text
src/main/resources/application.yml
```

如果没有这个目录，先执行：

```bash
cd /data/projects/ai-rag-system
mkdir -p src/main/resources
nano src/main/resources/application.yml
```

写入：

```yaml
server:
  port: 8080

rag:
  top-k: 3

  embedding:
    endpoint: http://localhost:11434/api/embeddings
    model: bge-m3

  llm:
    endpoint: http://localhost:11434/api/generate
    model: gpt-oss:20b

  chunk:
    type: markdown
    max-chars: 300
```

注意：

```yaml
top-k
```

会自动绑定到 Java 里的：

```java
topK
```

这是 Spring Boot 的宽松绑定规则。

---

# 3. 修改 Application.java

打开：

```text
src/main/java/com/ai/rag/Application.java
```

改成：

```java
package com.ai.rag;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class Application {

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
```

关键是：

```java
@ConfigurationPropertiesScan
```

它会让 Spring Boot 扫描 `@ConfigurationProperties` 配置类。

---

# 4. 创建 RagProperties

新建包：

```bash
mkdir -p src/main/java/com/ai/rag/config
```

新建文件：

```text
src/main/java/com/ai/rag/config/RagProperties.java
```

代码：

```java
package com.ai.rag.config;

import com.ai.rag.refactor.config.RagConfig;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "rag")
public class RagProperties {

    private int topK = 3;

    private Embedding embedding = new Embedding();

    private Llm llm = new Llm();

    private Chunk chunk = new Chunk();

    public RagConfig toRagConfig() {
        return new RagConfig(
                topK,
                embedding.endpoint,
                embedding.model,
                llm.endpoint,
                llm.model
        );
    }

    public int getTopK() {
        return topK;
    }

    public void setTopK(int topK) {
        this.topK = topK;
    }

    public Embedding getEmbedding() {
        return embedding;
    }

    public void setEmbedding(Embedding embedding) {
        this.embedding = embedding;
    }

    public Llm getLlm() {
        return llm;
    }

    public void setLlm(Llm llm) {
        this.llm = llm;
    }

    public Chunk getChunk() {
        return chunk;
    }

    public void setChunk(Chunk chunk) {
        this.chunk = chunk;
    }

    public static class Embedding {

        private String endpoint;

        private String model;

        public String getEndpoint() {
            return endpoint;
        }

        public void setEndpoint(String endpoint) {
            this.endpoint = endpoint;
        }

        public String getModel() {
            return model;
        }

        public void setModel(String model) {
            this.model = model;
        }
    }

    public static class Llm {

        private String endpoint;

        private String model;

        public String getEndpoint() {
            return endpoint;
        }

        public void setEndpoint(String endpoint) {
            this.endpoint = endpoint;
        }

        public String getModel() {
            return model;
        }

        public void setModel(String model) {
            this.model = model;
        }
    }

    public static class Chunk {

        private String type;

        private int maxChars;

        public String getType() {
            return type;
        }

        public void setType(String type) {
            this.type = type;
        }

        public int getMaxChars() {
            return maxChars;
        }

        public void setMaxChars(int maxChars) {
            this.maxChars = maxChars;
        }
    }
}
```

---

# 5. 这里为什么不用 record？

你可能会问：之前 `RagConfig` 用 record，为什么这里不用？

严格解释：

```text
RagConfig = 系统内部配置对象
RagProperties = Spring Boot 配置绑定对象
```

`@ConfigurationProperties` 用普通 Java Bean 更直观：

```text
private 字段
getter
setter
嵌套类
```

对你学习 Spring Boot 配置绑定更清楚。

---

# 6. 创建测试类 TestRagProperties

新建文件：

```text
src/main/java/com/ai/rag/refactor/demo/TestRagProperties.java
```

代码：

```java
package com.ai.rag.refactor.demo;

import com.ai.rag.Application;
import com.ai.rag.config.RagProperties;
import com.ai.rag.refactor.config.RagConfig;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

public class TestRagProperties {

    public static void main(String[] args) {

        try (ConfigurableApplicationContext context =
                     new SpringApplicationBuilder(Application.class)
                             .web(WebApplicationType.NONE)
                             .run(args)) {

            RagProperties properties = context.getBean(RagProperties.class);

            System.out.println("========== RAG PROPERTIES ==========");
            System.out.println("topK = " + properties.getTopK());

            System.out.println("\nembedding.endpoint = "
                    + properties.getEmbedding().getEndpoint());
            System.out.println("embedding.model    = "
                    + properties.getEmbedding().getModel());

            System.out.println("\nllm.endpoint = "
                    + properties.getLlm().getEndpoint());
            System.out.println("llm.model    = "
                    + properties.getLlm().getModel());

            System.out.println("\nchunk.type      = "
                    + properties.getChunk().getType());
            System.out.println("chunk.maxChars  = "
                    + properties.getChunk().getMaxChars());

            RagConfig ragConfig = properties.toRagConfig();

            System.out.println("\n========== CONVERT TO RagConfig ==========");
            System.out.println("topK = " + ragConfig.topK());
            System.out.println("embeddingEndpoint = " + ragConfig.embeddingEndpoint());
            System.out.println("embeddingModel    = " + ragConfig.embeddingModel());
            System.out.println("llmEndpoint       = " + ragConfig.llmEndpoint());
            System.out.println("llmModel          = " + ragConfig.llmModel());
        }
    }
}
```

这里用了：

```java
.web(WebApplicationType.NONE)
```

意思是：

```text
只启动 Spring 容器读取配置
不启动 Web 服务
```

因为这一课还不是 Controller 阶段。

---

# 7. 编译运行

执行：

```bash
mvn clean compile
```

然后：

```bash
mvn exec:java -Dexec.mainClass="com.ai.rag.refactor.demo.TestRagProperties"
```

预期输出类似：

```text
========== RAG PROPERTIES ==========
topK = 3

embedding.endpoint = http://localhost:11434/api/embeddings
embedding.model    = bge-m3

llm.endpoint = http://localhost:11434/api/generate
llm.model    = gpt-oss:20b

chunk.type      = markdown
chunk.maxChars  = 300

========== CONVERT TO RagConfig ==========
topK = 3
embeddingEndpoint = http://localhost:11434/api/embeddings
embeddingModel    = bge-m3
llmEndpoint       = http://localhost:11434/api/generate
llmModel          = gpt-oss:20b
```

---

# 8. 本课验收标准

这四点成立就通过：

```text
1. src/main/resources/application.yml 存在
2. RagProperties 能读取 rag.top-k / embedding / llm / chunk
3. TestRagProperties 能正常打印配置
4. RagProperties 能转换成 RagConfig
```

---

# 9. 架构意义

现在配置链路变成：

```text
application.yml
   ↓
RagProperties
   ↓
RagConfig
   ↓
RagBuilder
   ↓
RagFacade
```

这一课暂时只完成前半段：

```text
application.yml
   ↓
RagProperties
   ↓
RagConfig
```

下一课我们会继续做：

```text
RagProperties
   ↓
RagBuilder
   ↓
RagFacade Bean
```

也就是：

# W3 - Lesson 2：Spring Boot Bean 装配 RagFacade / IngestionPipeline

