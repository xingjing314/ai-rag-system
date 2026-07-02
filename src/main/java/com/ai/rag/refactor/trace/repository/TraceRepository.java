package com.ai.rag.refactor.trace.repository;

import com.ai.rag.refactor.trace.RagTraceEvent;

import java.util.List;

public interface TraceRepository {

    void save(RagTraceEvent event);

    List<RagTraceEvent> findAll();

    List<RagTraceEvent> findByTraceId(String traceId);

    void clear();
}