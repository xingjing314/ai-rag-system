package com.ai.rag.refactor.trace;

import java.util.UUID;

public record RagTraceContext(
        String traceId
) {

    public static RagTraceContext create() {
        return new RagTraceContext(UUID.randomUUID().toString());
    }
}