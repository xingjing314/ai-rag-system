package com.ai.rag;

import com.ai.rag.embedding.EmbeddingService;
import com.ai.rag.embedding.OllamaEmbeddingService;
import com.ai.rag.loader.DocumentLoader;
import com.ai.rag.vector.MilvusVectorStore;
import com.ai.rag.vector.VectorStore;

import java.util.List;

public class TestMilvusInsert {

    public static void main(String[] args) throws Exception {

//        DocumentLoader loader = new DocumentLoader();
//        EmbeddingService embeddingService = new OllamaEmbeddingService();
//        VectorStore vectorStore = new MilvusVectorStore();
//
//        List<String> chunks = loader.loadAndSplit(
//                "docs/informationization.md",
//                100
//        );
//
//        for (int i = 0; i < chunks.size(); i++) {
//
//            String chunk = chunks.get(i);
//            List<Float> vector = embeddingService.embed(chunk);
//
//            String id = "info_chunk_" + i;
//
//            vectorStore.insert(id, vector, chunk);
//        }
//
//        System.out.println("Insert finished. Total chunks = " + chunks.size());
    }
}