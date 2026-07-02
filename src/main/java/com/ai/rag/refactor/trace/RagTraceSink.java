package com.ai.rag.refactor.trace;

public interface RagTraceSink {

    void write(RagTraceEvent event);
}