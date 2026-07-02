package com.ai.rag.refactor.retriever;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class CacheRetriever implements Retriever {

    private final Retriever delegate;

    private final Map<String, List<String>> cache = new ConcurrentHashMap<>();

    public CacheRetriever(Retriever delegate) {
        this.delegate = delegate;
    }

    @Override
    public List<String> retrieve(String question) {

        List<String> cached = cache.get(question);

        if (cached != null) {
            System.out.println("[CacheRetriever] HIT: " + question);
            return new ArrayList<>(cached);
        }

        System.out.println("[CacheRetriever] MISS: " + question);

        List<String> results = delegate.retrieve(question);

        cache.put(
                question,
                List.copyOf(results)
        );

        return results;
    }

    public int size() {
        return cache.size();
    }

    public void clear() {
        cache.clear();
    }
}