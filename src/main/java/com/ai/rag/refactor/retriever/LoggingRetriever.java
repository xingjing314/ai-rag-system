package com.ai.rag.refactor.retriever;

import java.util.List;

public class LoggingRetriever implements Retriever {

    private final Retriever delegate;

    public LoggingRetriever(Retriever delegate) {
        this.delegate = delegate;
    }

    @Override
    public List<String> retrieve(String question) {

        System.out.println("\n========== [Retriever LOG] ==========");
        System.out.println("QUESTION: " + question);

        long start = System.currentTimeMillis();

        List<String> results = delegate.retrieve(question);

        long cost = System.currentTimeMillis() - start;

        System.out.println("TIME COST: " + cost + " ms");
        System.out.println("RESULT COUNT: " + results.size());

        for (int i = 0; i < results.size(); i++) {
            System.out.println("---- result " + (i + 1) + " ----");
            System.out.println(results.get(i));
        }

        System.out.println("=====================================\n");

        return results;
    }
}