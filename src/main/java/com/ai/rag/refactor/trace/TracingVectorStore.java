package com.ai.rag.refactor.trace;

import com.ai.rag.vector.VectorStore;

import java.util.List;

public class TracingVectorStore implements VectorStore {

    private final VectorStore delegate;
    private final StepExecutor stepExecutor;

    public TracingVectorStore(
            VectorStore delegate,
            StepExecutor stepExecutor
    ) {
        this.delegate = delegate;
        this.stepExecutor = stepExecutor;
    }

    @Override
    public void insert(String id, List<Float> vector, String text) {
        delegate.insert(id, vector, text);
    }

    @Override
    public List<String> search(List<Float> queryVector, int topK) {
        return stepExecutor.execute(
                RagTraceScope.current(),
                RagStep.VECTOR_SEARCH,
                queryVector,
                () -> delegate.search(queryVector, topK)
        );
    }
}