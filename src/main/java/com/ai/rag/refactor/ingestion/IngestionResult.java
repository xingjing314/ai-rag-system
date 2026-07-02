package com.ai.rag.refactor.ingestion;

public record IngestionResult(
        String documentId,
        String path,
        int chunkCount
) {
}