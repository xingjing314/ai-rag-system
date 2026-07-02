package com.ai.rag.embedding;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class OllamaEmbeddingService implements EmbeddingService {

    private final String endpoint;
    private final String model;

    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public OllamaEmbeddingService(String endpoint, String model) {
        this.endpoint = endpoint;
        this.model = model;
    }

    @Override
    public List<Float> embed(String text) {
        try {
            Map<String, Object> payload = Map.of(
                    "model", model,
                    "prompt", text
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
                        "Ollama embedding request failed. status="
                                + response.statusCode()
                                + ", body="
                                + response.body()
                );
            }

            JsonNode root = objectMapper.readTree(response.body());
            JsonNode embeddingNode = root.get("embedding");

            if (embeddingNode == null || !embeddingNode.isArray()) {
                throw new RuntimeException("Invalid Ollama embedding response: " + response.body());
            }

            List<Float> vector = new ArrayList<>();

            for (JsonNode node : embeddingNode) {
                vector.add((float) node.asDouble());
            }

            return vector;

        } catch (IOException | InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Embedding failed", e);
        }
    }
}