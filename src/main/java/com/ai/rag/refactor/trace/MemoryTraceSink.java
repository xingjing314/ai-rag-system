package com.ai.rag.refactor.trace;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MemoryTraceSink implements RagTraceSink {

    private final List<RagTraceEvent> events =
            Collections.synchronizedList(new ArrayList<>());

    @Override
    public void write(RagTraceEvent event) {
        events.add(event);
    }

    public List<RagTraceEvent> getAllEvents() {
        synchronized (events) {
            return new ArrayList<>(events);
        }
    }

    public List<RagTraceEvent> getEventsByTraceId(String traceId) {
        synchronized (events) {
            return events.stream()
                    .filter(event -> event.traceId().equals(traceId))
                    .toList();
        }
    }

    public void clear() {
        events.clear();
    }
}