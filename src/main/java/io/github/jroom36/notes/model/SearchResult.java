/* (c) 2026 alexey-yurganov, MIT License */

package io.github.jroom36.notes.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SearchResult {
    private Note note;
    private double score;
}
