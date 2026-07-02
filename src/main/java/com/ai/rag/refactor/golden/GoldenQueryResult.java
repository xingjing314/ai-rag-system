package com.ai.rag.refactor.golden;

import java.util.List;

public record GoldenQueryResult(
        String id,
        String question,
        boolean passed,
        List<String> expectedKeywords,
        List<String> missingKeywords,
        String answer
) {
}