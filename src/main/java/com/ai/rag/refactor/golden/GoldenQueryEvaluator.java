package com.ai.rag.refactor.golden;

import com.ai.rag.refactor.facade.RagFacade;
import com.ai.rag.refactor.model.RagResponse;

import java.util.ArrayList;
import java.util.List;

public class GoldenQueryEvaluator {

    private final RagFacade ragFacade;

    public GoldenQueryEvaluator(RagFacade ragFacade) {
        this.ragFacade = ragFacade;
    }

    public GoldenQueryResult evaluate(GoldenQuery query) {

        RagResponse response = ragFacade.ask(query.question());

        String joinedContexts = String.join(
                "\n",
                response.context().contexts()
        );

        List<String> missingKeywords = new ArrayList<>();

        for (String keyword : query.expectedKeywords()) {
            if (!joinedContexts.contains(keyword)) {
                missingKeywords.add(keyword);
            }
        }

        boolean passed = missingKeywords.isEmpty();

        return new GoldenQueryResult(
                query.id(),
                query.question(),
                passed,
                query.expectedKeywords(),
                missingKeywords,
                response.answer()
        );
    }

    public List<GoldenQueryResult> evaluateAll(List<GoldenQuery> queries) {

        List<GoldenQueryResult> results = new ArrayList<>();

        for (GoldenQuery query : queries) {
            results.add(evaluate(query));
        }

        return results;
    }
}