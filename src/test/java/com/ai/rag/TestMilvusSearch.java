package com.ai.rag;

import com.ai.rag.embedding.EmbeddingService;
import com.ai.rag.embedding.OllamaEmbeddingService;
import com.ai.rag.vector.MilvusVectorStore;
import com.ai.rag.vector.VectorStore;

import java.util.List;

public class TestMilvusSearch {

    public static void main(String[] args) {

//        EmbeddingService embeddingService = new OllamaEmbeddingService();
//        VectorStore vectorStore = new MilvusVectorStore();
//
//        String question = "什么是信息化？";
//
//        List<Float> queryVector = embeddingService.embed(question);
//
//        List<String> results = vectorStore.search(queryVector, 3);
//
//        System.out.println("QUESTION: " + question);
//        System.out.println("TOPK RESULTS:");
//
//        for (int i = 0; i < results.size(); i++) {
//            System.out.println("---- result " + (i + 1) + " ----");
//            System.out.println(results.get(i));
//        }
    }
}