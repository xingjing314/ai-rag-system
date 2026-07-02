package com.ai.rag.refactor.trace;

public class ConsoleRagTraceHook implements RagTraceHook {

    @Override
    public void onStart(RagTraceEvent event) {
        System.out.println("\n[TRACE START]");
        System.out.println("traceId = " + event.traceId());
        System.out.println("step    = " + event.step());
        System.out.println("input   = " + event.inputSummary());
    }

    @Override
    public void onSuccess(RagTraceEvent event) {
        System.out.println("[TRACE SUCCESS]");
        System.out.println("traceId = " + event.traceId());
        System.out.println("step    = " + event.step());
        System.out.println("cost    = " + event.costMs() + " ms");
        System.out.println("output  = " + event.outputSummary());
    }

    @Override
    public void onError(RagTraceEvent event) {
        System.out.println("[TRACE ERROR]");
        System.out.println("traceId = " + event.traceId());
        System.out.println("step    = " + event.step());
        System.out.println("cost    = " + event.costMs() + " ms");
        System.out.println("error   = " + event.errorMessage());
    }
}