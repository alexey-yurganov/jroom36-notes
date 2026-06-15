package io.github.jroom36.notes.service;

import io.github.jroom36.notes.config.OllamaConfig;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;

@Service
public class ReactiveEmbeddingService {
    private static final String EMBEDDINGS_PATH = "/api/embeddings";

    private final WebClient webClient;
    private final ObjectMapper objectMapper;
    private final String embeddingsModel;

    public ReactiveEmbeddingService(WebClient.Builder webClientBuilder, ObjectMapper objectMapper, OllamaConfig config) {
        this.objectMapper = objectMapper;
        this.embeddingsModel = config.getEmbeddingsModel();
        this.webClient = webClientBuilder.baseUrl(config.getHost()).build();
    }

    public Mono<List<Float>> generateEmbedding(String text) {
        if (!StringUtils.hasText(text)) {
            return Mono.error(new IllegalArgumentException("Text must not be blank"));
        }

        return webClient.post()
                .uri(EMBEDDINGS_PATH)
                .bodyValue(makeEmbeddingBody(text))
                .retrieve()
                .bodyToMono(JsonNode.class)
                .mapNotNull(ReactiveEmbeddingService::parseEmbedding);
    }

    private ObjectNode makeEmbeddingBody(String text) {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("model", embeddingsModel);
        body.put("prompt", text);
        return body;
    }

    private static List<Float> parseEmbedding(JsonNode response) {
        JsonNode embedding = response.get("embedding");
        if (embedding == null || !embedding.isArray()) {
            throw new RuntimeException("Invalid embedding response from Ollama");
        }
        List<Float> vector = new ArrayList<>(embedding.size());
        for (JsonNode n : embedding) {
            vector.add(n.floatValue());
        }
        return vector;
    }
}
