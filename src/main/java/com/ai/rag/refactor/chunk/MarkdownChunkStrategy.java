package com.ai.rag.refactor.chunk;

import java.util.ArrayList;
import java.util.List;

public class MarkdownChunkStrategy implements ChunkStrategy {

    private final int maxChars;

    public MarkdownChunkStrategy(int maxChars) {
        if (maxChars <= 0) {
            throw new IllegalArgumentException("maxChars must be positive");
        }

        this.maxChars = maxChars;
    }

    @Override
    public List<String> split(String text) {

        List<String> chunks = new ArrayList<>();

        if (text == null || text.isBlank()) {
            return chunks;
        }

        String[] lines = text.split("\\R");

        StringBuilder current = new StringBuilder();

        for (String line : lines) {

            boolean isHeading = line.startsWith("#");

            if (isHeading && !current.isEmpty()) {
                flush(chunks, current);
            }

            if (current.length() + line.length() + 1 > maxChars && !current.isEmpty()) {
                flush(chunks, current);
            }

            current.append(line).append("\n");
        }

        flush(chunks, current);

        return chunks;
    }

    private void flush(List<String> chunks, StringBuilder current) {
        String value = current.toString().trim();

        if (!value.isBlank()) {
            chunks.add(value);
        }

        current.setLength(0);
    }
}