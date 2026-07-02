package com.ai.rag.refactor.trace.replay;

import com.ai.rag.refactor.trace.RagStep;
import com.ai.rag.refactor.trace.RagTracePhase;

public record ReplayFrame(

        int index,
        String traceId,
        RagStep step,
        RagTracePhase phase,
        String input,
        String output,
        long costMs

) {
}