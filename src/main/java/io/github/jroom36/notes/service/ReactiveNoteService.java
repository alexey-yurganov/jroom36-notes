/* (c) 2026 alexey-yurganov, MIT License */

package io.github.jroom36.notes.service;

import io.github.jroom36.notes.model.Note;
import io.github.jroom36.notes.model.NoteDocument;
import io.github.jroom36.notes.model.NoteRequest;
import io.github.jroom36.notes.model.SearchRequest;
import io.github.jroom36.notes.model.SearchResult;
import io.github.jroom36.notes.repository.ReactiveQdrantNoteRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

@Service
public class ReactiveNoteService {
    private static final double DEFAULT_THRESHOLD = 0.0;

    private final ReactiveQdrantNoteRepository repository;
    private final ReactiveEmbeddingService embeddingService;

    public ReactiveNoteService(ReactiveQdrantNoteRepository repository, ReactiveEmbeddingService embeddingService) {
        this.repository = repository;
        this.embeddingService = embeddingService;
    }

    public Mono<Note> createNote(NoteRequest request) {
        Note note = new Note(request.content());
        return embeddingService.generateEmbedding(note.getContent())
                .flatMap(embedding -> {
                    NoteDocument doc = NoteDocument.fromNote(note, embedding);
                    return repository.save(doc).thenReturn(note);
                });
    }

    public Mono<Note> getNote(String id) {
        return repository.findById(id).map(NoteDocument::toNote);
    }

    public Flux<Note> getAllNotes(int page, int size) {
        return repository.findAll(size, null).map(NoteDocument::toNote);
    }

    public Mono<Note> updateNote(String id, NoteRequest request) {
        return repository.findById(id)
                .flatMap(existingDoc -> {
                    Note note = existingDoc.toNote();
                    note.setContent(request.content());
                    return embeddingService.generateEmbedding(note.getContent())
                            .flatMap(embedding -> {
                                NoteDocument doc = NoteDocument.fromNote(note, embedding);
                                return repository.save(doc).thenReturn(note);
                            });
                });
    }

    public Mono<Void> deleteNote(String id) {
        return repository.deleteById(id);
    }

    public Flux<SearchResult> search(String query, int limit) {
        return embeddingService.generateEmbedding(query)
                .flatMapMany(embedding -> repository.search(new SearchRequest(embedding, DEFAULT_THRESHOLD, limit)));
    }

    public Flux<SearchResult> searchWithThreshold(String query, float threshold, int limit) {
        return embeddingService.generateEmbedding(query)
                .flatMapMany(embedding -> repository.search(new SearchRequest(embedding, threshold, limit)));
    }

    public Flux<SearchResult> searchStream(String query, int limit) {
        return search(query, limit);
    }

    public Flux<Note> bulkCreateNotes(List<NoteRequest> requests) {
        return Flux.fromIterable(requests).flatMap(this::createNote, 5);
    }
}
