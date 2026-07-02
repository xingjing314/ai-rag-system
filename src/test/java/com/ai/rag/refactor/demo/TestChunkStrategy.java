package com.ai.rag.refactor.demo;

import com.ai.rag.loader.DocumentLoader;
import com.ai.rag.refactor.chunk.ChunkStrategy;
import com.ai.rag.refactor.chunk.FixedSizeChunkStrategy;
import com.ai.rag.refactor.chunk.MarkdownChunkStrategy;

import java.util.List;

public class TestChunkStrategy {

    public static void main(String[] args) throws Exception {

        DocumentLoader loader = new DocumentLoader();

        String path = "docs/informationization.md";

        ChunkStrategy fixedStrategy = new FixedSizeChunkStrategy(100);

        List<String> fixedChunks = loader.loadAndSplit(path, fixedStrategy);

        System.out.println("========== FIXED SIZE CHUNKS ==========");
        System.out.println("chunk count = " + fixedChunks.size());

        for (int i = 0; i < Math.min(3, fixedChunks.size()); i++) {
            System.out.println("---- fixed chunk " + (i + 1) + " ----");
            System.out.println(fixedChunks.get(i));
        }

        ChunkStrategy markdownStrategy = new MarkdownChunkStrategy(300);

        List<String> markdownChunks = loader.loadAndSplit(path, markdownStrategy);

        System.out.println("\n========== MARKDOWN CHUNKS ==========");
        System.out.println("chunk count = " + markdownChunks.size());

        for (int i = 0; i < Math.min(3, markdownChunks.size()); i++) {
            System.out.println("---- markdown chunk " + (i + 1) + " ----");
            System.out.println(markdownChunks.get(i));
        }
    }
}