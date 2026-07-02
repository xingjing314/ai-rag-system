package com.ai.rag.config;

import com.ai.rag.embedding.EmbeddingService;
import com.ai.rag.embedding.OllamaEmbeddingService;
import com.ai.rag.loader.DocumentLoader;
import com.ai.rag.refactor.builder.RagBuilder;
import com.ai.rag.refactor.chunk.ChunkStrategy;
import com.ai.rag.refactor.chunk.FixedSizeChunkStrategy;
import com.ai.rag.refactor.chunk.MarkdownChunkStrategy;
import com.ai.rag.refactor.config.RagConfig;
import com.ai.rag.refactor.facade.RagFacade;
import com.ai.rag.refactor.ingestion.IngestionPipeline;
import com.ai.rag.refactor.trace.RepositoryTraceSink;
import com.ai.rag.refactor.trace.repository.InMemoryTraceRepository;
import com.ai.rag.refactor.trace.repository.TraceRepository;
import com.ai.rag.vector.MilvusVectorStore;
import com.ai.rag.vector.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RagBeanConfig {

    @Bean
    public TraceRepository traceRepository() {
        return new InMemoryTraceRepository();
    }

    @Bean
    public RagFacade ragFacade(
            RagProperties ragProperties,
            TraceRepository traceRepository
    ) {
        RagConfig ragConfig = ragProperties.toRagConfig();

        return new RagBuilder()
                .withConfig(ragConfig)
                .withTraceSink(new RepositoryTraceSink(traceRepository))
                .build();
    }

    @Bean
    public DocumentLoader documentLoader() {
        return new DocumentLoader();
    }

    @Bean
    public ChunkStrategy chunkStrategy(RagProperties ragProperties) {

        String type = ragProperties.getChunk().getType();
        int maxChars = ragProperties.getChunk().getMaxChars();

        if ("fixed".equalsIgnoreCase(type)) {
            return new FixedSizeChunkStrategy(maxChars);
        }

        if ("markdown".equalsIgnoreCase(type)) {
            return new MarkdownChunkStrategy(maxChars);
        }

        throw new IllegalArgumentException("Unsupported chunk strategy type: " + type);
    }

    @Bean
    public EmbeddingService ingestionEmbeddingService(RagProperties ragProperties) {
        RagConfig ragConfig = ragProperties.toRagConfig();

        return new OllamaEmbeddingService(
                ragConfig.embeddingEndpoint(),
                ragConfig.embeddingModel()
        );
    }

    @Bean
    public VectorStore ingestionVectorStore() {
        return new MilvusVectorStore();
    }

    @Bean
    public IngestionPipeline ingestionPipeline(
            DocumentLoader documentLoader,
            ChunkStrategy chunkStrategy,
            EmbeddingService ingestionEmbeddingService,
            VectorStore ingestionVectorStore
    ) {
        return new IngestionPipeline(
                documentLoader,
                chunkStrategy,
                ingestionEmbeddingService,
                ingestionVectorStore
        );
    }
}