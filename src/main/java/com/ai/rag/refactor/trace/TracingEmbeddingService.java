package com.ai.rag.refactor.trace;

import com.ai.rag.embedding.EmbeddingService;

import java.util.List;

public class TracingEmbeddingService implements EmbeddingService {

    private final EmbeddingService delegate;
    private final StepExecutor stepExecutor;

    public TracingEmbeddingService(
            EmbeddingService delegate,
            StepExecutor stepExecutor
    ) {
        this.delegate = delegate;
        this.stepExecutor = stepExecutor;
    }

    @Override
    public List<Float> embed(String text) {
        return stepExecutor.execute(
                RagTraceScope.current(),
                RagStep.QUESTION_EMBEDDING,
                text,
                () -> delegate.embed(text)
        );
    }
}