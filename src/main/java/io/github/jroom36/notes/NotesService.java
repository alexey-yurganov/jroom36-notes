/* (c) 2026 alexey-yurganov, MIT License */

package io.github.jroom36.notes;

import io.github.jroom36.notes.model.Note;
import io.github.jroom36.notes.model.NoteRequest;
import io.github.jroom36.notes.model.SearchResult;
import lombok.AllArgsConstructor;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

@Service
@AllArgsConstructor
public class NotesService {
    private final NotesRepository repository;

    public Mono<Note> createNote(NoteRequest request) {
        return repository.save(request.content());
    }

    public Mono<Note> getNote(UUID id) {
        return repository.findById(id);
    }

    public Mono<Note> updateNote(UUID id, NoteRequest request) {
        repository.deleteById(id);
        return repository.save(id, request.content());
    }

    public Mono<Boolean> deleteNote(UUID id) {
        return repository.deleteById(id);
    }

    public Flux<SearchResult> search(SearchRequest searchRequest) {
        return repository.search(searchRequest);
    }

    public Flux<Note> bulkCreateNotes(List<NoteRequest> requests) {
        return Flux.fromIterable(requests).flatMap(this::createNote, 5);
    }
}
