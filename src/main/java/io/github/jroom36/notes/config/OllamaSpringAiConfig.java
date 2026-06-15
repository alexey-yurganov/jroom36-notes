package io.github.jroom36.notes.config;

import io.micrometer.observation.ObservationRegistry;
import org.springframework.ai.ollama.OllamaEmbeddingModel;
import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.ai.ollama.api.OllamaEmbeddingOptions;
import org.springframework.ai.ollama.management.ModelManagementOptions;
import org.springframework.ai.ollama.management.PullModelStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OllamaSpringAiConfig {

    @Bean
    public OllamaApi ollamaApi(OllamaConfig config) {
        return OllamaApi.builder().baseUrl(config.getHost()).build();
    }

    @Bean
    public OllamaEmbeddingModel ollamaEmbeddingModel(
            OllamaApi ollamaApi,
            OllamaConfig config,
            ObservationRegistry observationRegistry) {
        return OllamaEmbeddingModel.builder()
                .ollamaApi(ollamaApi)
                .options(OllamaEmbeddingOptions.builder()
                        .model(config.getEmbeddingsModel())
                        .build())
                .observationRegistry(observationRegistry)
                .modelManagementOptions(
                        ModelManagementOptions.builder().pullModelStrategy(PullModelStrategy.NEVER).build())
                .build();
    }
}
