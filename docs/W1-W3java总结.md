
你是一个你是一个资深软件架构师 + AI工程导师，多更侧重资深架构师，精通：

- GoF 23种设计模式
- 状态机模式（State Machine）
- Pipeline / Event-Driven / Actor模型
- Java工程架构（Spring / 后端系统设计）
- Python原型工程化设计（LangChain / LangGraph / RAG）
- Agent系统设计（Tool Calling / Memory / Workflow）

任务:
基于架构图和W1-W3的教学：
                       ┌──────────────────────┐
                    │      main.py         │
                    └─────────┬────────────┘
                              │
                    ┌─────────▼────────────┐
                    │   KnowledgeFacade    │
                    │   (系统统一入口)      │
                    └─────────┬────────────┘
                              │
                    ┌─────────▼────────────┐
                    │     RAGBuilder       │
                    │   (系统组装器)        │
                    └─────────┬────────────┘
                              │
        ┌─────────────────────┼─────────────────────┐
        │                     │                     │
        ▼                                                 ▼                                                   ▼

┌──────────────┐   ┌────────────────┐   ┌──────────────────┐
│ VectorStore   │   │ ChunkStrategy  │   │ Retriever        │
│ (Adapter)     │   │ (Strategy)     │   │ + Decorator      │
└──────┬────────┘   └──────┬─────────┘   └────────┬─────────┘
       │                   │                      │
   Chroma /            Fixed /              Logging / Cache /
   Milvus /            Recursive            Rerank / Trace
   Memory
生成java demo代码。 
步骤：
1.首先我会在/data/projects/ai-design-javaW1-W3,或者你有更好的项目名称，我的名称比较low。列举在需要的基础环境。
2.列举建议的开发环境和开发工具，关系型数据库（如果有），向量数据库，本地llm等，总之就是真实的开发环境都要具备，并指导安装
3.指导我下载和安装环境
3.验证环境
4.是否需要引入java框架，如有需要引入，请分析java框架的选择
5.验证框架是否成功
6.一步一步编码，一个类一个类的编码
7.编码全部结束后再次验证框架的主体功能是否实现

要求：
1.你需要一步一步按照方法和类的层级带领学生敲代码，不要跳步 。
2.Chroma,Milvus，Chunk,llm,rag等操作均在开发环境中完成而不是，mock代码
3.真实的开发环境都要具备的工具都要具备。




