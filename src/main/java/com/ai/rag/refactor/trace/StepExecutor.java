package com.ai.rag.refactor.trace;

import com.ai.rag.refactor.model.RagResponse;

import java.util.List;
import java.util.function.Supplier;

public class StepExecutor {

    private final List<RagTraceHook> hooks;

    public StepExecutor(List<RagTraceHook> hooks) {
        this.hooks = hooks;
    }

    public <T> T execute(
            RagTraceContext traceContext,
            RagStep step,
            Object input,
            Supplier<T> action
    ) {

        String inputSummary = summarize(input);

        RagTraceEvent startEvent = new RagTraceEvent(
                traceContext.traceId(),
                step,
                RagTracePhase.START,
                inputSummary,
                null,
                0,
                null
        );

        hooks.forEach(hook -> hook.onStart(startEvent));

        long start = System.currentTimeMillis();

        try {
            T output = action.get();

            long cost = System.currentTimeMillis() - start;

            RagTraceEvent successEvent = new RagTraceEvent(
                    traceContext.traceId(),
                    step,
                    RagTracePhase.SUCCESS,
                    inputSummary,
                    summarize(output),
                    cost,
                    null
            );

            hooks.forEach(hook -> hook.onSuccess(successEvent));

            return output;

        } catch (RuntimeException e) {
            long cost = System.currentTimeMillis() - start;

            RagTraceEvent errorEvent = new RagTraceEvent(
                    traceContext.traceId(),
                    step,
                    RagTracePhase.ERROR,
                    inputSummary,
                    null,
                    cost,
                    e.getMessage()
            );

            hooks.forEach(hook -> hook.onError(errorEvent));

            throw e;
        }
    }

    private String summarize(Object value) {

        if (value == null) {
            return "null";
        }

        if (value instanceof String text) {
            return shorten(text);
        }

        if (value instanceof RagResponse response) {
            return "RagResponse(answer=" + shorten(response.answer()) + ")";
        }

        if (value instanceof List<?> list) {
            if (list.isEmpty()) {
                return "List(size=0)";
            }

            Object first = list.get(0);

            if (first instanceof Float) {
                return "Vector(size=" + list.size() + ", first=" + list.subList(0, Math.min(5, list.size())) + ")";
            }

            return "List(size=" + list.size() + ", first=" + shorten(String.valueOf(first)) + ")";
        }

        return shorten(String.valueOf(value));
    }

    private String shorten(String text) {
        if (text == null) {
            return "null";
        }

        String normalized = text.replace("\n", "\\n");

        if (normalized.length() <= 300) {
            return normalized;
        }

        return normalized.substring(0, 300) + "...";
    }
}