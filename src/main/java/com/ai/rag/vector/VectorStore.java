package com.ai.rag.vector;

import java.util.List;

public interface VectorStore {

    void insert(String id, List<Float> vector, String text);
    List<String> search(List<Float> queryVector, int topK);
}