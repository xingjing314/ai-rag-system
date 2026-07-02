package com.ai.rag.refactor.trace;

import com.ai.rag.llm.LlmService;

public class TracingLlmService implements LlmService {

    private final LlmService delegate;
    private final StepExecutor stepExecutor;

    public TracingLlmService(
            LlmService delegate,
            StepExecutor stepExecutor
    ) {
        this.delegate = delegate;
        this.stepExecutor = stepExecutor;
    }

    @Override
    public String generate(String prompt) {
        return stepExecutor.execute(
                RagTraceScope.current(),
                RagStep.LLM_GENERATE,
                prompt,
                () -> delegate.generate(prompt)
        );
    }
}