package com.ai.rag.refactor.trace.repository;

import com.ai.rag.refactor.trace.RagTraceEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class InMemoryTraceRepository implements TraceRepository {

    private final List<RagTraceEvent> events =
            Collections.synchronizedList(new ArrayList<>());

    @Override
    public void save(RagTraceEvent event) {
        events.add(event);
    }

    @Override
    public List<RagTraceEvent> findAll() {
        synchronized (events) {
            return new ArrayList<>(events);
        }
    }

    @Override
    public List<RagTraceEvent> findByTraceId(String traceId) {
        synchronized (events) {
            return events.stream()
                    .filter(event -> event.traceId().equals(traceId))
                    .toList();
        }
    }

    @Override
    public void clear() {
        events.clear();
    }
}