package com.ai.rag.refactor.pipeline;

import com.ai.rag.llm.LlmService;
import com.ai.rag.prompt.PromptService;
import com.ai.rag.refactor.model.RagContext;
import com.ai.rag.refactor.model.RagResponse;
import com.ai.rag.refactor.retriever.Retriever;
import com.ai.rag.refactor.trace.RagStep;
import com.ai.rag.refactor.trace.RagTraceContext;
import com.ai.rag.refactor.trace.RagTraceScope;
import com.ai.rag.refactor.trace.StepExecutor;

import java.util.List;

public class RagPipeline {

    private final Retriever retriever;
    private final PromptService promptService;
    private final LlmService llmService;
    private final StepExecutor stepExecutor;

    public RagPipeline(
            Retriever retriever,
            PromptService promptService,
            LlmService llmService,
            StepExecutor stepExecutor
    ) {
        this.retriever = retriever;
        this.promptService = promptService;
        this.llmService = llmService;
        this.stepExecutor = stepExecutor;
    }

    public RagResponse run(String question) {

        RagTraceContext traceContext = RagTraceContext.create();

        return RagTraceScope.runWith(traceContext, () -> {

            String tracedQuestion = stepExecutor.execute(
                    traceContext,
                    RagStep.QUESTION_RECEIVED,
                    question,
                    () -> question
            );

            List<String> contexts = retriever.retrieve(tracedQuestion);

            String prompt = promptService.build(tracedQuestion, contexts);

            String answer = llmService.generate(prompt);

            RagContext ragContext = new RagContext(
                    traceContext.traceId(),
                    tracedQuestion,
                    contexts,
                    prompt
            );

            RagResponse response = new RagResponse(
                    ragContext,
                    answer
            );

            return stepExecutor.execute(
                    traceContext,
                    RagStep.ANSWER_OUTPUT,
                    response,
                    () -> response
            );
        });
    }
}