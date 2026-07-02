package com.ai.rag.refactor.demo;

import com.ai.rag.refactor.builder.RagBuilder;
import com.ai.rag.refactor.facade.RagFacade;
import com.ai.rag.refactor.golden.GoldenQuery;
import com.ai.rag.refactor.golden.GoldenQueryEvaluator;
import com.ai.rag.refactor.golden.GoldenQueryResult;

import java.util.List;

public class TestGoldenQuery {

    public static void main(String[] args) {

        RagFacade ragFacade = new RagBuilder()
                .build();

        GoldenQueryEvaluator evaluator =
                new GoldenQueryEvaluator(ragFacade);

        List<GoldenQuery> queries = List.of(
                new GoldenQuery(
                        "GQ-001",
                        "什么是信息化？",
                        List.of("信息化", "信息", "智能化")
                ),
                new GoldenQuery(
                        "GQ-002",
                        "国家信息化体系有哪些要素？",
                        List.of("国家信息化体系", "要素")
                ),
                new GoldenQuery(
                        "GQ-003",
                        "信息化和现代信息技术有什么关系？",
                        List.of("计算机", "网络", "通信")
                )
        );

        List<GoldenQueryResult> results =
                evaluator.evaluateAll(queries);

        int passed = 0;

        System.out.println("\n========== GOLDEN QUERY RESULT ==========");

        for (GoldenQueryResult result : results) {

            if (result.passed()) {
                passed++;
            }

            System.out.println("\n[" + result.id() + "]");
            System.out.println("question = " + result.question());
            System.out.println("status   = " + (result.passed() ? "PASS" : "FAIL"));

            if (!result.passed()) {
                System.out.println("missing  = " + result.missingKeywords());
            }

            System.out.println("answer   = " + shorten(result.answer()));
        }

        System.out.println("\n========== SUMMARY ==========");
        System.out.println("passed = " + passed);
        System.out.println("total  = " + results.size());
        System.out.println("rate   = " + passed + "/" + results.size());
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