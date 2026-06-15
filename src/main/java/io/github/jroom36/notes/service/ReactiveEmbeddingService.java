package io.github.jroom36.notes.service;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.ArrayList;
import java.util.List;

@Service
public class ReactiveEmbeddingService {

    private final EmbeddingModel embeddingModel;

    public ReactiveEmbeddingService(EmbeddingModel embeddingModel) {
        this.embeddingModel = embeddingModel;
    }

    public Mono<List<Float>> generateEmbedding(String text) {
        if (!StringUtils.hasText(text)) {
            return Mono.error(new IllegalArgumentException("Text must not be blank"));
        }
        return Mono.fromCallable(() -> {
            float[] vector = embeddingModel.embed(text);
            List<Float> result = new ArrayList<>(vector.length);
            for (float v : vector) {
                result.add(v);
            }
            return result;
        }).subscribeOn(Schedulers.boundedElastic());
    }
}
