package com.ai.rag.refactor.retriever;

import com.ai.rag.embedding.EmbeddingService;
import com.ai.rag.vector.VectorStore;

import java.util.List;

public class VectorStoreRetriever implements Retriever {

    private final EmbeddingService embeddingService;
    private final VectorStore vectorStore;
    private final int topK;

    public VectorStoreRetriever(
            EmbeddingService embeddingService,
            VectorStore vectorStore,
            int topK
    ) {
        this.embeddingService = embeddingService;
        this.vectorStore = vectorStore;
        this.topK = topK;
    }

    @Override
    public List<String> retrieve(String question) {

        List<Float> queryVector = embeddingService.embed(question);

        return vectorStore.search(queryVector, topK);
    }
}