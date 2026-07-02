package com.ai.rag.refactor.trace;

import com.ai.rag.prompt.PromptService;

import java.util.List;

public class TracingPromptService implements PromptService {

    private final PromptService delegate;
    private final StepExecutor stepExecutor;

    public TracingPromptService(
            PromptService delegate,
            StepExecutor stepExecutor
    ) {
        this.delegate = delegate;
        this.stepExecutor = stepExecutor;
    }

    @Override
    public String build(String question, List<String> contexts) {
        return stepExecutor.execute(
                RagTraceScope.current(),
                RagStep.PROMPT_BUILD,
                contexts,
                () -> delegate.build(question, contexts)
        );
    }
}