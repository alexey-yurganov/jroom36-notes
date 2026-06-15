package io.github.jroom36.notes.service;

import io.github.jroom36.notes.client.OllamaClient;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.List;

@Service
public class ReactiveEmbeddingService {

    private final OllamaClient ollamaClient;

    public ReactiveEmbeddingService(OllamaClient ollamaClient) {
        this.ollamaClient = ollamaClient;
    }

    public Mono<List<Float>> generateEmbedding(String text) {
        if (text == null || text.isBlank()) {
            return Mono.error(new IllegalArgumentException("Text must not be blank"));
        }
        String truncated = text.length() > 8000 ? text.substring(0, 8000) : text;
        return ollamaClient.generateEmbedding(truncated);
    }
}
