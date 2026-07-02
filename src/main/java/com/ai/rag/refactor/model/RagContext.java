package com.ai.rag.refactor.model;

import java.util.List;

public record RagContext(
        String traceId,
        String question,
        List<String> contexts,
        String prompt
) {
}