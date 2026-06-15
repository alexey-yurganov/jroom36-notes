/* (c) 2026 alexey-yurganov, MIT License */

package io.github.jroom36.notes.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import static java.lang.String.format;

@Setter @ConfigurationProperties(prefix = "qdrant")
public class QdrantConfig {
    private String host = "localhost";
    private int port = 6334;
    @Getter
    private String collection = "notes";

    public String buildBaseUrl() {
        return format("http://%s:%d", host, port);
    }
}
