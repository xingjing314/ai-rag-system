package com.ai.rag.refactor.builder;

import com.ai.rag.embedding.EmbeddingService;
import com.ai.rag.embedding.OllamaEmbeddingService;
import com.ai.rag.llm.LlmService;
import com.ai.rag.llm.OllamaLlmService;
import com.ai.rag.prompt.PromptBuilder;
import com.ai.rag.prompt.PromptService;
import com.ai.rag.refactor.config.RagConfig;
import com.ai.rag.refactor.facade.RagFacade;
import com.ai.rag.refactor.pipeline.RagPipeline;
import com.ai.rag.refactor.retriever.Retriever;
import com.ai.rag.refactor.retriever.VectorStoreRetriever;
import com.ai.rag.refactor.trace.ConsoleRagTraceSink;
import com.ai.rag.refactor.trace.RagTraceSink;
import com.ai.rag.refactor.trace.SinkRagTraceHook;
import com.ai.rag.refactor.trace.StepExecutor;
import com.ai.rag.refactor.trace.TracingEmbeddingService;
import com.ai.rag.refactor.trace.TracingLlmService;
import com.ai.rag.refactor.trace.TracingPromptService;
import com.ai.rag.refactor.trace.TracingVectorStore;
import com.ai.rag.vector.MilvusVectorStore;
import com.ai.rag.vector.VectorStore;
import com.ai.rag.refactor.retriever.CacheRetriever;

import java.util.ArrayList;
import java.util.List;

public class RagBuilder {

    private RagConfig config = RagConfig.defaultConfig();

    private final List<RagTraceSink> traceSinks = new ArrayList<>();

    public RagBuilder() {
        this.traceSinks.add(new ConsoleRagTraceSink());
    }

    public RagBuilder withConfig(RagConfig config) {
        this.config = config;
        return this;
    }

    public RagBuilder withTraceSink(RagTraceSink sink) {
        this.traceSinks.add(sink);
        return this;
    }

    public RagBuilder withTraceSinks(List<RagTraceSink> sinks) {
        this.traceSinks.addAll(sinks);
        return this;
    }

    public RagFacade build() {

        StepExecutor stepExecutor = new StepExecutor(
                List.of(
                        new SinkRagTraceHook(traceSinks)
                )
        );

        EmbeddingService rawEmbeddingService = new OllamaEmbeddingService(
                config.embeddingEndpoint(),
                config.embeddingModel()
        );

        EmbeddingService embeddingService = new TracingEmbeddingService(
                rawEmbeddingService,
                stepExecutor
        );

        VectorStore rawVectorStore = new MilvusVectorStore();

        VectorStore vectorStore = new TracingVectorStore(
                rawVectorStore,
                stepExecutor
        );

//        Retriever retriever = new VectorStoreRetriever(
//                embeddingService,
//                vectorStore,
//                config.topK()
//        );
        Retriever baseRetriever = new VectorStoreRetriever(
                embeddingService,
                vectorStore,
                config.topK()
        );
        Retriever retriever = new CacheRetriever(baseRetriever);

        PromptService rawPromptService = new PromptBuilder();

        PromptService promptService = new TracingPromptService(
                rawPromptService,
                stepExecutor
        );

        LlmService rawLlmService = new OllamaLlmService(
                config.llmEndpoint(),
                config.llmModel()
        );

        LlmService llmService = new TracingLlmService(
                rawLlmService,
                stepExecutor
        );

        RagPipeline pipeline = new RagPipeline(
                retriever,
                promptService,
                llmService,
                stepExecutor
        );

        return new RagFacade(pipeline);
    }
}