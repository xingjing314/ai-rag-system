package com.ai.rag.refactor.trace.query;

import com.ai.rag.refactor.trace.RagStep;
import com.ai.rag.refactor.trace.RagTraceEvent;
import com.ai.rag.refactor.trace.RagTracePhase;
import com.ai.rag.refactor.trace.repository.TraceRepository;

import java.util.List;

public class TraceQueryService {

    private final TraceRepository repository;

    public TraceQueryService(TraceRepository repository) {
        this.repository = repository;
    }

    public List<RagTraceEvent> findByStep(String traceId, RagStep step) {
        return repository.findByTraceId(traceId)
                .stream()
                .filter(event -> event.step() == step)
                .toList();
    }

    public List<RagTraceEvent> findErrors(String traceId) {
        return repository.findByTraceId(traceId)
                .stream()
                .filter(event -> event.phase() == RagTracePhase.ERROR)
                .toList();
    }

    public List<RagTraceEvent> findSlowEvents(String traceId, long thresholdMs) {
        return repository.findByTraceId(traceId)
                .stream()
                .filter(event -> event.phase() == RagTracePhase.SUCCESS)
                .filter(event -> event.costMs() >= thresholdMs)
                .toList();
    }

    public long totalSuccessCost(String traceId) {
        return repository.findByTraceId(traceId)
                .stream()
                .filter(event -> event.phase() == RagTracePhase.SUCCESS)
                .mapToLong(RagTraceEvent::costMs)
                .sum();
    }
}