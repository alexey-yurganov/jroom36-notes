/* (c) 2026 alexey-yurganov, MIT License */

package io.github.jroom36.notes.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "ollama")
public record OllamaConfig(String host, String embeddingsModel) {}
