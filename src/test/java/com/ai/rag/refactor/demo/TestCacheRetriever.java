package com.ai.rag.refactor.demo;

import com.ai.rag.refactor.builder.RagBuilder;
import com.ai.rag.refactor.facade.RagFacade;
import com.ai.rag.refactor.model.RagResponse;

public class TestCacheRetriever {

    public static void main(String[] args) {

        String question = "什么是信息化？";

        RagFacade ragFacade = new RagBuilder()
                .build();

        System.out.println("\n========== FIRST ASK ==========");
        RagResponse first = ragFacade.ask(question);

        System.out.println("ANSWER 1:");
        System.out.println(first.answer());

        System.out.println("\n========== SECOND ASK ==========");
        RagResponse second = ragFacade.ask(question);

        System.out.println("ANSWER 2:");
        System.out.println(second.answer());
    }
}