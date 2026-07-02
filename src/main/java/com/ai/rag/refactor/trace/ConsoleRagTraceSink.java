package com.ai.rag.refactor.trace;

public class ConsoleRagTraceSink implements RagTraceSink {

    @Override
    public void write(RagTraceEvent event) {

        System.out.println("\n[TRACE " + event.phase() + "]");
        System.out.println("traceId = " + event.traceId());
        System.out.println("step    = " + event.step());

        if (event.inputSummary() != null) {
            System.out.println("input   = " + event.inputSummary());
        }

        if (event.outputSummary() != null) {
            System.out.println("output  = " + event.outputSummary());
        }

        if (event.costMs() > 0) {
            System.out.println("cost    = " + event.costMs() + " ms");
        }

        if (event.errorMessage() != null) {
            System.out.println("error   = " + event.errorMessage());
        }
    }
}