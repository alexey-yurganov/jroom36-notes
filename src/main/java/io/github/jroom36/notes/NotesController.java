/* (c) 2026 alexey-yurganov, MIT License */

package io.github.jroom36.notes;

import io.github.jroom36.notes.model.Note;
import io.github.jroom36.notes.model.NoteRequest;
import io.github.jroom36.notes.model.SearchResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

import static org.springframework.http.ResponseEntity.notFound;

@RestController
@RequestMapping("/api/notes")
@AllArgsConstructor
public class NotesController {
    private final NotesService noteService;
    private final RAGService ragService;

    @PostMapping
    public Mono<ResponseEntity<Note>> createNote(@Valid @RequestBody NoteRequest request) {
        return noteService.createNote(request).map(ResponseEntity::ok);
    }

    @PostMapping("/bulk")
    public Flux<Note> bulkCreateNotes(@RequestBody List<@Valid NoteRequest> requests) {
        return noteService.bulkCreateNotes(requests);
    }

    @GetMapping("/{id}")
    public Mono<ResponseEntity<Note>> getNote(@PathVariable UUID id) {
        return noteService.getNote(id).map(ResponseEntity::ok).defaultIfEmpty(notFound().build());
    }

    @PutMapping("/{id}")
    public Mono<ResponseEntity<Note>> updateNote(@PathVariable UUID id, @Valid @RequestBody NoteRequest request) {
        return noteService.updateNote(id, request).map(ResponseEntity::ok).defaultIfEmpty(notFound().build());
    }

    @DeleteMapping("/{id}")
    public Mono<ResponseEntity<Boolean>> deleteNote(@PathVariable UUID id) {
        return noteService.deleteNote(id).then(Mono.just(ResponseEntity.noContent().build()));
    }

    @GetMapping("/search")
    public Flux<SearchResult> search(
            @RequestParam String q,
            @RequestParam(defaultValue = "0.5") float threshold,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int limit) {
        return noteService.search(SearchRequest.builder().query(q).topK(limit).similarityThreshold(threshold).build());
    }

    @GetMapping("/ask")
    public Mono<String> ask(
            @RequestParam String q,
            @RequestParam(defaultValue = "0.5") float threshold,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int limit) {
        return ragService.ask(SearchRequest.builder().query(q).topK(limit).similarityThreshold(threshold).build());
    }
}
