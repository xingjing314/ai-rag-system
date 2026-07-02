package com.ai.rag.refactor.chunk;

import java.util.ArrayList;
import java.util.List;

public class FixedSizeChunkStrategy implements ChunkStrategy {

    private final int chunkSize;

    public FixedSizeChunkStrategy(int chunkSize) {
        if (chunkSize <= 0) {
            throw new IllegalArgumentException("chunkSize must be positive");
        }

        this.chunkSize = chunkSize;
    }

    @Override
    public List<String> split(String text) {

        List<String> chunks = new ArrayList<>();

        if (text == null || text.isBlank()) {
            return chunks;
        }

        for (int i = 0; i < text.length(); i += chunkSize) {
            int end = Math.min(text.length(), i + chunkSize);
            chunks.add(text.substring(i, end));
        }

        return chunks;
    }
}