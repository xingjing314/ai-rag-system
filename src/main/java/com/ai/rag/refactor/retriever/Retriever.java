package com.ai.rag.refactor.retriever;

import com.ai.rag.refactor.trace.RagTraceContext;

import java.util.List;

public interface Retriever {

    List<String> retrieve(String question);

    default List<String> retrieve(String question, RagTraceContext traceContext) {
        return retrieve(question);
    }
}