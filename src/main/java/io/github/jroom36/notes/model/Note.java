package io.github.jroom36.notes.model;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class Note {
    private String id;
    private String content;
    @JsonIgnore
    private List<Float> embedding;
    private Instant createdAt;

    public Note(String content) {
        this.id = UUID.randomUUID().toString();
        this.content = content;
        this.createdAt = Instant.now();
    }
}
