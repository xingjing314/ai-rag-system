package com.ai.rag.api.dto;

public record IngestionLoadRequest(
        String documentId,
        String path
) {
}