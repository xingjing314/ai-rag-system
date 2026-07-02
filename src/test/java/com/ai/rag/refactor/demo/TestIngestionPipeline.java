package com.ai.rag.refactor.demo;

import com.ai.rag.embedding.EmbeddingService;
import com.ai.rag.embedding.OllamaEmbeddingService;
import com.ai.rag.loader.DocumentLoader;
import com.ai.rag.refactor.chunk.ChunkStrategy;
import com.ai.rag.refactor.chunk.MarkdownChunkStrategy;
import com.ai.rag.refactor.config.RagConfig;
import com.ai.rag.refactor.ingestion.IngestionPipeline;
import com.ai.rag.refactor.ingestion.IngestionResult;
import com.ai.rag.vector.MilvusVectorStore;
import com.ai.rag.vector.VectorStore;

public class TestIngestionPipeline {

    public static void main(String[] args) throws Exception {

        RagConfig config = RagConfig.defaultConfig();

        DocumentLoader documentLoader = new DocumentLoader();

        ChunkStrategy chunkStrategy = new MarkdownChunkStrategy(300);

        EmbeddingService embeddingService = new OllamaEmbeddingService(
                config.embeddingEndpoint(),
                config.embeddingModel()
        );

        VectorStore vectorStore = new MilvusVectorStore();

        IngestionPipeline ingestionPipeline = new IngestionPipeline(
                documentLoader,
                chunkStrategy,
                embeddingService,
                vectorStore
        );

        String documentId = "informationization_md_v2";
        String path = "docs/informationization.md";

        IngestionResult result = ingestionPipeline.ingest(
                documentId,
                path
        );

        System.out.println("========== INGESTION RESULT ==========");
        System.out.println("documentId = " + result.documentId());
        System.out.println("path       = " + result.path());
        System.out.println("chunks     = " + result.chunkCount());
    }
}