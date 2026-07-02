package com.ai.rag.refactor.trace.metrics;

import com.ai.rag.refactor.trace.RagStep;
import com.ai.rag.refactor.trace.RagTraceEvent;
import com.ai.rag.refactor.trace.RagTracePhase;
import com.ai.rag.refactor.trace.repository.TraceRepository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TraceMetricsService {

    private final TraceRepository repository;

    public TraceMetricsService(TraceRepository repository) {
        this.repository = repository;
    }

    public TraceMetrics calculate(String traceId) {

        List<RagTraceEvent> successEvents = repository.findByTraceId(traceId)
                .stream()
                .filter(event -> event.phase() == RagTracePhase.SUCCESS)
                .toList();

        Map<RagStep, Long> costByStep = new LinkedHashMap<>();

        long totalCost = 0;
        RagStep slowestStep = null;
        long slowestCost = 0;

        for (RagTraceEvent event : successEvents) {

            long cost = event.costMs();

            totalCost += cost;

            costByStep.merge(
                    event.step(),
                    cost,
                    Long::sum
            );

            if (cost > slowestCost) {
                slowestCost = cost;
                slowestStep = event.step();
            }
        }

        return new TraceMetrics(
                traceId,
                totalCost,
                slowestStep,
                slowestCost,
                costByStep
        );
    }
}