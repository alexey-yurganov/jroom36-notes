package io.github.jroom36.notes.model;
/* (c) 2026 alexey-yurganov, MIT License */

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

import static java.util.Objects.nonNull;
import static java.util.UUID.randomUUID;

@Getter
@Setter
@NoArgsConstructor
@Accessors(chain = true)
public class Note {
    private static final String PAYLOAD_CONTENT_FIELD = "content";
    private static final String PAYLOAD_CREATED_AT_FIELD = "created_at";

    private String id = randomUUID().toString();
    private Instant createdAt = Instant.now();
    private String content;

    public Note(String content) {
        this.content = content;
    }

    Map<String, Object> toMap() {
        Map<String, Object> payload = new HashMap<>();
        payload.put(PAYLOAD_CONTENT_FIELD, content);
        payload.put(PAYLOAD_CREATED_AT_FIELD, createdAt.toString());
        return payload;
    }

    Note fillFromMap(Map<String, Object> payload) {
        if (nonNull(payload)) {
            content = ((String) payload.get(PAYLOAD_CONTENT_FIELD));

            if (nonNull(payload.get(PAYLOAD_CREATED_AT_FIELD))) {
                createdAt = (Instant.parse((String) payload.get(PAYLOAD_CREATED_AT_FIELD)));
            }
        }
        return this;
    }
}
