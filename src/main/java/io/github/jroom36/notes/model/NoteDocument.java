/* (c) 2026 alexey-yurganov, MIT License */

package io.github.jroom36.notes.model;

import java.util.List;
import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NoteDocument {
    private String id;
    private List<Float> vector;
    private Map<String, Object> payload;

    public Note toNote() {
        return new Note().setId(id).fillFromMap(payload);
    }

    public static NoteDocument fromNote(Note note, Embedding embedding) {
        return new NoteDocument(note.getId(), embedding.vector(), note.toMap());
    }
}
