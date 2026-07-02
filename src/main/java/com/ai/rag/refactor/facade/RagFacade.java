package com.ai.rag.refactor.facade;

import com.ai.rag.refactor.model.RagResponse;
import com.ai.rag.refactor.pipeline.RagPipeline;

public class RagFacade {

    private final RagPipeline pipeline;

    public RagFacade(RagPipeline pipeline) {
        this.pipeline = pipeline;
    }

    public RagResponse ask(String question) {
        return pipeline.run(question);
    }

    public String answer(String question) {
        return ask(question).answer();
    }
}