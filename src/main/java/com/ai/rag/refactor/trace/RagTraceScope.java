package com.ai.rag.refactor.trace;

import java.util.function.Supplier;

public final class RagTraceScope {

    private static final ThreadLocal<RagTraceContext> HOLDER = new ThreadLocal<>();

    private RagTraceScope() {
    }

    public static RagTraceContext current() {
        RagTraceContext context = HOLDER.get();

        if (context == null) {
            throw new IllegalStateException("No RagTraceContext bound to current thread");
        }

        return context;
    }

    public static <T> T runWith(RagTraceContext context, Supplier<T> action) {
        RagTraceContext previous = HOLDER.get();

        HOLDER.set(context);

        try {
            return action.get();
        } finally {
            if (previous == null) {
                HOLDER.remove();
            } else {
                HOLDER.set(previous);
            }
        }
    }
}