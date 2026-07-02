package com.ai.rag.refactor.trace;

public record RagTraceEvent(
        String traceId,
        RagStep step,
        RagTracePhase phase,
        String inputSummary,
        String outputSummary,
        long costMs,
        String errorMessage
) {
}