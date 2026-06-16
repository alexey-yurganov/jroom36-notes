/* (c) 2026 alexey-yurganov, MIT License */

package io.github.jroom36.notes.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import static java.lang.String.format;

@ConfigurationProperties(prefix = "qdrant")
public record QdrantConfig(String host, int port, String collection) {
    public String buildBaseUrl() {
        return format("http://%s:%d", host, port);
    }
}
