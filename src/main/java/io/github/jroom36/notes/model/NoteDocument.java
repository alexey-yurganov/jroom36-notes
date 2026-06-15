package io.github.jroom36.notes.model;

import java.time.Instant;
import java.util.HashMap;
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
        Note note = new Note();
        note.setId(id);
        if (payload != null) {
            note.setContent((String) payload.get("content"));
            if (payload.get("created_at") != null) {
                note.setCreatedAt(Instant.parse((String) payload.get("created_at")));
            }
        }
        note.setEmbedding(vector);
        return note;
    }

    public static NoteDocument fromNote(Note note) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("content", note.getContent());
        payload.put("created_at", note.getCreatedAt().toString());
        return new NoteDocument(note.getId(), note.getEmbedding(), payload);
    }
}
