package com.ai.rag.api.dto;

import com.ai.rag.refactor.ingestion.IngestionResult;

public record IngestionLoadResponse(
        String documentId,
        String path,
        int chunkCount
) {

    public static IngestionLoadResponse from(IngestionResult result) {
        return new IngestionLoadResponse(
                result.documentId(),
                result.path(),
                result.chunkCount()
        );
    }
}