package com.ai.rag.refactor.trace;

public enum RagStep {

    QUESTION_RECEIVED,
    QUESTION_EMBEDDING,
    VECTOR_SEARCH,
    PROMPT_BUILD,
    LLM_GENERATE,
    ANSWER_OUTPUT
}