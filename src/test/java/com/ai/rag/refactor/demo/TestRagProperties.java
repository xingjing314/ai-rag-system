package com.ai.rag.refactor.demo;

import com.ai.rag.Application;
import com.ai.rag.config.RagProperties;
import com.ai.rag.refactor.config.RagConfig;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

public class TestRagProperties {

    public static void main(String[] args) {

        try (ConfigurableApplicationContext context =
                     new SpringApplicationBuilder(Application.class)
                             .web(WebApplicationType.NONE)
                             .run(args)) {

            RagProperties properties = context.getBean(RagProperties.class);

            System.out.println("========== RAG PROPERTIES ==========");
            System.out.println("topK = " + properties.getTopK());

            System.out.println("\nembedding.endpoint = "
                    + properties.getEmbedding().getEndpoint());
            System.out.println("embedding.model    = "
                    + properties.getEmbedding().getModel());

            System.out.println("\nllm.endpoint = "
                    + properties.getLlm().getEndpoint());
            System.out.println("llm.model    = "
                    + properties.getLlm().getModel());

            System.out.println("\nchunk.type      = "
                    + properties.getChunk().getType());
            System.out.println("chunk.maxChars  = "
                    + properties.getChunk().getMaxChars());

            RagConfig ragConfig = properties.toRagConfig();

            System.out.println("\n========== CONVERT TO RagConfig ==========");
            System.out.println("topK = " + ragConfig.topK());
            System.out.println("embeddingEndpoint = " + ragConfig.embeddingEndpoint());
            System.out.println("embeddingModel    = " + ragConfig.embeddingModel());
            System.out.println("llmEndpoint       = " + ragConfig.llmEndpoint());
            System.out.println("llmModel          = " + ragConfig.llmModel());
        }
    }
}