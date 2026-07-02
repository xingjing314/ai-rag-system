package com.ai.rag.refactor.trace;

public interface RagTraceHook {

    void onStart(RagTraceEvent event);

    void onSuccess(RagTraceEvent event);

    void onError(RagTraceEvent event);
}