/* (c) 2026 alexey-yurganov, MIT License */

package io.github.jroom36.notes.repository;

import io.github.jroom36.notes.client.QdrantClient;
import io.github.jroom36.notes.model.NoteDocument;
import io.github.jroom36.notes.model.SearchResult;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

@Repository
public class ReactiveQdrantNoteRepository {

    private final QdrantClient qdrantClient;

    public ReactiveQdrantNoteRepository(QdrantClient qdrantClient) {
        this.qdrantClient = qdrantClient;
    }

    public Mono<Void> save(NoteDocument doc) {
        return qdrantClient.upsertPoint(doc);
    }

    public Mono<NoteDocument> findById(String id) {
        return qdrantClient.getPoint(id);
    }

    public Flux<NoteDocument> findAll(int limit, String lastId) {
        return qdrantClient.getAllPoints(limit, lastId);
    }

    public Mono<Void> deleteById(String id) {
        return qdrantClient.deletePoint(id);
    }

    public Flux<SearchResult> search(List<Float> vector, int limit) {
        return qdrantClient.searchPoints(vector, limit);
    }

    public Flux<SearchResult> searchWithThreshold(List<Float> vector, float threshold, int limit) {
        return qdrantClient.searchPointsWithThreshold(vector, threshold, limit);
    }
}
