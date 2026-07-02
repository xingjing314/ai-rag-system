package com.ai.rag.refactor.golden;

import java.util.List;

public record GoldenQuery(
        String id,
        String question,
        List<String> expectedKeywords
) {
}