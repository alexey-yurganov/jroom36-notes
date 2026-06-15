/* (c) 2026 alexey-yurganov, MIT License */

package io.github.jroom36.notes.service;

import io.github.jroom36.notes.config.OllamaConfig;
import io.github.jroom36.notes.model.Embedding;
import lombok.AllArgsConstructor;
import tools.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

@Service
@AllArgsConstructor
public class ReactiveEmbeddingService {
    private static final String EMBEDDINGS_PATH = "/api/embeddings";
    private static final String MODEL_FIELD = "model";
    private static final String PROMPT_FIELD = "prompt";

    private WebClient webClient;
    private final ObjectMapper objectMapper;
    private final OllamaConfig ollamaConfig;

    public ReactiveEmbeddingService(WebClient.Builder webClientBuilder,
            OllamaConfig ollamaConfig, ObjectMapper objectMapper) {
        this.webClient = webClientBuilder.baseUrl(ollamaConfig.getHost()).build();
        this.ollamaConfig = ollamaConfig;
        this.objectMapper = objectMapper;
    }

    public Mono<Embedding> generateEmbedding(String text) {
        if (!StringUtils.hasText(text)) {
            return Mono.error(new IllegalArgumentException("Text must not be blank"));
        }
        return webClient.post()
                .uri(EMBEDDINGS_PATH)
                .bodyValue(makeEmbeddingRequest((text)))
                .retrieve()
                .bodyToMono(JsonNode.class)
                .mapNotNull(Embedding::parseEmbedding);
    }

    private ObjectNode makeEmbeddingRequest(String text) {
        return objectMapper.createObjectNode()
                .put(MODEL_FIELD, ollamaConfig.getEmbeddingsModel()).put(PROMPT_FIELD, text);
    }
}
