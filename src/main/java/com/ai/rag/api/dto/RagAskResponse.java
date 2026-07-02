package com.ai.rag.api.dto;

import com.ai.rag.refactor.model.RagResponse;

import java.util.List;

public record RagAskResponse(
        String traceId,
        String question,
        List<String> contexts,
        String answer
) {

    public static RagAskResponse from(RagResponse response) {
        return new RagAskResponse(
                response.context().traceId(),
                response.context().question(),
                response.context().contexts(),
                response.answer()
        );
    }
}