/* (c) 2026 alexey-yurganov, MIT License */

package io.github.jroom36.notes.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Setter @Getter
@ConfigurationProperties(prefix = "ollama")
public class OllamaConfig {
    private String host;
    private String embeddingsModel;
}
