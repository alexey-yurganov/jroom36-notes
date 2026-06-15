/* (c) 2026 alexey-yurganov, MIT License */

package io.github.jroom36.notes.model;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class NoteRequest {

    @NotBlank(message = "Content is required")
    private String content;
}
