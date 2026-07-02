package com.ai.rag.refactor.ingestion;

import com.ai.rag.embedding.EmbeddingService;
import com.ai.rag.loader.DocumentLoader;
import com.ai.rag.refactor.chunk.ChunkStrategy;
import com.ai.rag.vector.VectorStore;

import java.util.List;

public class IngestionPipeline {

    private final DocumentLoader documentLoader;
    private final ChunkStrategy chunkStrategy;
    private final EmbeddingService embeddingService;
    private final VectorStore vectorStore;

    public IngestionPipeline(
            DocumentLoader documentLoader,
            ChunkStrategy chunkStrategy,
            EmbeddingService embeddingService,
            VectorStore vectorStore
    ) {
        this.documentLoader = documentLoader;
        this.chunkStrategy = chunkStrategy;
        this.embeddingService = embeddingService;
        this.vectorStore = vectorStore;
    }

    public IngestionResult ingest(
            String documentId,
            String path
    ) throws Exception {

        // 1. load + split
        List<String> chunks = documentLoader.loadAndSplit(
                path,
                chunkStrategy
        );

        // 2. embed + insert
        for (int i = 0; i < chunks.size(); i++) {

            String chunk = chunks.get(i);

            List<Float> vector = embeddingService.embed(chunk);

            String chunkId = documentId + "_chunk_" + i;

            vectorStore.insert(
                    chunkId,
                    vector,
                    chunk
            );
        }

        return new IngestionResult(
                documentId,
                path,
                chunks.size()
        );
    }
}