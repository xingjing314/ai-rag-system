package com.ai.rag.loader;

import com.ai.rag.refactor.chunk.ChunkStrategy;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

public class DocumentLoader {

    public String load(String path) throws Exception {
        return Files.readString(Paths.get(path));
    }

    public List<String> loadAndSplit(
            String path,
            ChunkStrategy chunkStrategy
    ) throws Exception {

        String content = load(path);

        return chunkStrategy.split(content);
    }
}