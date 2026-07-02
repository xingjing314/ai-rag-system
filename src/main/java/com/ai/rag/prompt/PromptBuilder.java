package com.ai.rag.prompt;

import java.util.List;

public class PromptBuilder implements PromptService {

    @Override
    public String build(String question, List<String> contexts) {

        StringBuilder contextBuilder = new StringBuilder();

        for (int i = 0; i < contexts.size(); i++) {
            contextBuilder
                    .append("【资料")
                    .append(i + 1)
                    .append("】\n")
                    .append(contexts.get(i))
                    .append("\n\n");
        }

        return """
                你是一个严谨的知识问答助手。
                
                请只根据下面给定的资料回答问题。
                如果资料中没有答案，请回答：资料中没有足够信息。
                
                资料：
                %s
                
                问题：
                %s
                
                请用中文给出清晰、简洁的回答。
                """.formatted(contextBuilder, question);
    }
}