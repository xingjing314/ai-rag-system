package com.ai.rag.refactor.trace.metrics;

import com.ai.rag.refactor.trace.RagStep;

import java.util.Map;

public record TraceMetrics(
        String traceId,
        long totalCostMs,
        RagStep slowestStep,
        long slowestCostMs,
        Map<RagStep, Long> costByStep
) {
}