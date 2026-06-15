/* (c) 2026 alexey-yurganov, MIT License */

package io.github.jroom36.notes.controller;

import io.github.jroom36.notes.model.Note;
import io.github.jroom36.notes.model.NoteRequest;
import io.github.jroom36.notes.model.SearchResult;
import io.github.jroom36.notes.service.ReactiveNoteService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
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

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/notes")
public class ReactiveNoteController {

    private final ReactiveNoteService noteService;

    public ReactiveNoteController(ReactiveNoteService noteService) {
        this.noteService = noteService;
    }

    @PostMapping
    public Mono<ResponseEntity<Note>> createNote(@Valid @RequestBody NoteRequest request) {
        return noteService.createNote(request)
                .map(note -> ResponseEntity
                        .created(URI.create("/api/notes/" + note.getId()))
                        .body(note));
    }

    @GetMapping("/{id}")
    public Mono<ResponseEntity<Note>> getNote(@PathVariable String id) {
        return noteService.getNote(id)
                .map(ResponseEntity::ok)
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    @GetMapping
    public Flux<Note> getAllNotes(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return noteService.getAllNotes(page, size);
    }

    @PutMapping("/{id}")
    public Mono<ResponseEntity<Note>> updateNote(@PathVariable String id,
                                                  @Valid @RequestBody NoteRequest request) {
        return noteService.updateNote(id, request)
                .map(ResponseEntity::ok)
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public Mono<ResponseEntity<Void>> deleteNote(@PathVariable String id) {
        return noteService.deleteNote(id)
                .then(Mono.just(ResponseEntity.noContent().build()));
    }

    @GetMapping("/search")
    public Flux<SearchResult> search(
            @RequestParam String q,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int limit) {
        return noteService.search(q, limit);
    }

    @GetMapping("/search/threshold")
    public Flux<SearchResult> searchWithThreshold(
            @RequestParam String q,
            @RequestParam(defaultValue = "0.5") float threshold,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int limit) {
        return noteService.searchWithThreshold(q, threshold, limit);
    }

    @GetMapping(value = "/search/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<SearchResult>> searchStream(
            @RequestParam String q,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int limit) {
        return noteService.searchStream(q, limit)
                .map(result -> ServerSentEvent.<SearchResult>builder()
                        .data(result)
                        .event("search-result")
                        .build())
                .concatWith(Flux.just(
                        ServerSentEvent.<SearchResult>builder()
                                .event("complete")
                                .data(null)
                                .build()));
    }

    @PostMapping("/bulk")
    public Flux<Note> bulkCreateNotes(@RequestBody List<@Valid NoteRequest> requests) {
        return noteService.bulkCreateNotes(requests);
    }
}
