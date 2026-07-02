package com.ai.rag.refactor.demo;

import com.ai.rag.Application;
import com.ai.rag.refactor.facade.RagFacade;
import com.ai.rag.refactor.ingestion.IngestionPipeline;
import com.ai.rag.refactor.ingestion.IngestionResult;
import com.ai.rag.refactor.model.RagResponse;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

public class TestSpringBeans {

    public static void main(String[] args) throws Exception {

        try (ConfigurableApplicationContext context =
                     new SpringApplicationBuilder(Application.class)
                             .web(WebApplicationType.NONE)
                             .run(args)) {

            RagFacade ragFacade = context.getBean(RagFacade.class);
            IngestionPipeline ingestionPipeline =
                    context.getBean(IngestionPipeline.class);

            System.out.println("========== SPRING BEAN CHECK ==========");
            System.out.println("RagFacade bean = " + ragFacade.getClass().getName());
            System.out.println("IngestionPipeline bean = " + ingestionPipeline.getClass().getName());

            System.out.println("\n========== RAG ASK TEST ==========");
            RagResponse response = ragFacade.ask("什么是信息化？");

            System.out.println("traceId = " + response.context().traceId());
            System.out.println("question = " + response.context().question());
            System.out.println("answer = " + shorten(response.answer()));

            System.out.println("\n========== INGESTION BEAN TEST ==========");

            String documentId = "spring_informationization_" + System.currentTimeMillis();

            IngestionResult result = ingestionPipeline.ingest(
                    documentId,
                    "docs/informationization.md"
            );

            System.out.println("documentId = " + result.documentId());
            System.out.println("path = " + result.path());
            System.out.println("chunkCount = " + result.chunkCount());
        }
    }

    private static String shorten(String text) {
        if (text == null) {
            return "";
        }

        String normalized = text.replace("\n", " ");

        if (normalized.length() <= 120) {
            return normalized;
        }

        return normalized.substring(0, 120) + "...";
    }
}