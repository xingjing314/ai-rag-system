package com.ai.rag.prompt;

import java.util.List;

public interface PromptService {

    String build(String question, List<String> contexts);
}