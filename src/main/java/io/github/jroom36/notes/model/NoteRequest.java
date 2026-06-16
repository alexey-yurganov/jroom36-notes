/* (c) 2026 alexey-yurganov, MIT License */

package io.github.jroom36.notes.model;

import jakarta.validation.constraints.NotBlank;

public record NoteRequest(@NotBlank(message = "Content is required") String content) {}
