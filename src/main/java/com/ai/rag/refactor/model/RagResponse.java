package com.ai.rag.refactor.model;

public record RagResponse(
        RagContext context,
        String answer
) {
}