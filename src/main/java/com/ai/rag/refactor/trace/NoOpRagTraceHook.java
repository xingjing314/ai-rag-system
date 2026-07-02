package com.ai.rag.refactor.trace;

public class NoOpRagTraceHook implements RagTraceHook {

    @Override
    public void onStart(RagTraceEvent event) {
    }

    @Override
    public void onSuccess(RagTraceEvent event) {
    }

    @Override
    public void onError(RagTraceEvent event) {
    }
}