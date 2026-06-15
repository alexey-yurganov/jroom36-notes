package io.github.jroom36.notes.client;

import io.github.jroom36.notes.config.OllamaConfig;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;

@Component
public class OllamaClient {

    private final WebClient webClient;
    private final ObjectMapper objectMapper;
    private final String embeddingsModel;

    public OllamaClient(WebClient.Builder webClientBuilder, ObjectMapper objectMapper,
                        OllamaConfig config) {
        this.objectMapper = objectMapper;
        this.embeddingsModel = config.getEmbeddingsModel();
        this.webClient = webClientBuilder.baseUrl(config.getHost()).build();
    }

    public Mono<List<Float>> generateEmbedding(String text) {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("model", embeddingsModel);
        body.put("prompt", text);

        return webClient.post()
                .uri("/api/embeddings")
                .bodyValue(body)
                .retrieve()
                .bodyToMono(JsonNode.class)
                .mapNotNull(response -> {
                    JsonNode embedding = response.get("embedding");
                    if (embedding == null || !embedding.isArray()) {
                        throw new RuntimeException("Invalid embedding response from Ollama");
                    }
                    List<Float> vector = new ArrayList<>(embedding.size());
                    for (JsonNode n : embedding) {
                        vector.add((float) n.asDouble());
                    }
                    return vector;
                });
    }
}
