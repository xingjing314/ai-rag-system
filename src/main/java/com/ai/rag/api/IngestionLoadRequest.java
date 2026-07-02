package com.ai.rag.api;

public record IngestionLoadRequest(
        String documentId,
        String path
) {
}