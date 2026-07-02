package com.ai.rag;

import com.ai.rag.embedding.EmbeddingService;
import com.ai.rag.embedding.OllamaEmbeddingService;
import com.ai.rag.llm.LlmService;
import com.ai.rag.llm.OllamaLlmService;
import com.ai.rag.prompt.PromptBuilder;
import com.ai.rag.vector.MilvusVectorStore;
import com.ai.rag.vector.VectorStore;

import java.util.List;

public class TestRagAnswer {

    public static void main(String[] args) {

//        String question = "什么是信息化？";
//
//        EmbeddingService embeddingService = new OllamaEmbeddingService();
//        VectorStore vectorStore = new MilvusVectorStore();
//        PromptBuilder promptBuilder = new PromptBuilder();
//        LlmService llmService = new OllamaLlmService();
//
//        // 1. 问题向量化
//        List<Float> queryVector = embeddingService.embed(question);
//
//        // 2. 从 Milvus 检索知识片段
//        List<String> contexts = vectorStore.search(queryVector, 3);
//
//        // 3. 构造 Prompt
//        String prompt = promptBuilder.build(question, contexts);
//
//        System.out.println("========== PROMPT ==========");
//        System.out.println(prompt);
//
//        // 4. 调用 LLM
//        String answer = llmService.generate(prompt);
//
//        System.out.println("========== ANSWER ==========");
//        System.out.println(answer);
    }
}