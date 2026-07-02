package com.ai.rag.refactor.chunk;
import java.util.List;
public interface ChunkStrategy {
    List<String> split(String text);
}
