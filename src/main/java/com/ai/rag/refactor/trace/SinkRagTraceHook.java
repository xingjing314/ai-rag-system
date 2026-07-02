package com.ai.rag.refactor.trace;

import java.util.List;

public class SinkRagTraceHook implements RagTraceHook {

    private final List<RagTraceSink> sinks;

    public SinkRagTraceHook(List<RagTraceSink> sinks) {
        this.sinks = sinks;
    }

    @Override
    public void onStart(RagTraceEvent event) {
        write(event);
    }

    @Override
    public void onSuccess(RagTraceEvent event) {
        write(event);
    }

    @Override
    public void onError(RagTraceEvent event) {
        write(event);
    }

    private void write(RagTraceEvent event) {
        for (RagTraceSink sink : sinks) {
            sink.write(event);
        }
    }
}