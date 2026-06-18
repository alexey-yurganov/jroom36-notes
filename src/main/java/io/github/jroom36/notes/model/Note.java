/* (c) 2026 alexey-yurganov, MIT License */

package io.github.jroom36.notes.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.springframework.ai.document.Document;

@Getter
@Setter
@NoArgsConstructor
@Accessors(chain = true)
public class Note {
    private String id;
    private String content;

    public static Note from(Document document) {
        Note note = new Note();
        note.id = document.getId();
        note.content = document.getText();
        return note;
    }
}
