package com.ai.rag.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;

public class OllamaLlmService implements LlmService {

    private final String endpoint;
    private final String model;

    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public OllamaLlmService(String endpoint, String model) {
        this.endpoint = endpoint;
        this.model = model;
    }

    @Override
    public String generate(String prompt) {
        try {
            Map<String, Object> payload = Map.of(
                    "model", model,
                    "prompt", prompt,
                    "stream", false
            );

            String requestBody = objectMapper.writeValueAsString(payload);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() != 200) {
                throw new RuntimeException(
                        "Ollama generate failed. status="
                                + response.statusCode()
                                + ", body="
                                + response.body()
                );
            }

            JsonNode root = objectMapper.readTree(response.body());
            JsonNode answerNode = root.get("response");

            if (answerNode == null) {
                throw new RuntimeException("Invalid Ollama response: " + response.body());
            }

            return answerNode.asText();

        } catch (IOException | InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("LLM generate failed", e);
        }
    }
}