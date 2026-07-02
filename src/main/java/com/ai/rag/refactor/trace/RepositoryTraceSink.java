package com.ai.rag.refactor.trace;

import com.ai.rag.refactor.trace.repository.TraceRepository;

public class RepositoryTraceSink implements RagTraceSink {

    private final TraceRepository traceRepository;

    public RepositoryTraceSink(TraceRepository traceRepository) {
        this.traceRepository = traceRepository;
    }

    @Override
    public void write(RagTraceEvent event) {
        traceRepository.save(event);
    }
}