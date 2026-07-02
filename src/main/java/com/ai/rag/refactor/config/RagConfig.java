package com.ai.rag.refactor.config;

public record RagConfig(
        int topK,
        String embeddingEndpoint,
        String embeddingModel,
        String llmEndpoint,
        String llmModel
) {

    public static RagConfig defaultConfig() {
        return new RagConfig(
                3,
                "http://localhost:11434/api/embeddings",
                "bge-m3",
                "http://localhost:11434/api/generate",
                "gpt-oss:20b"
        );
    }
}