package io.github.jroom36.notes.model;

/* (c) 2026 alexey-yurganov, MIT License */

public record SearchRequest(Embedding embedding, double threshold, int limit) {
}
