/* (c) 2026 alexey-yurganov, MIT License */

package io.github.jroom36.notes;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

import io.github.jroom36.notes.model.Note;
import io.github.jroom36.notes.model.SearchResult;
import lombok.AllArgsConstructor;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.Filter.Expression;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import static java.util.UUID.randomUUID;
import static java.util.stream.Collectors.toSet;
import static org.springframework.ai.vectorstore.filter.Filter.ExpressionType.EQ;
import static reactor.core.publisher.Mono.fromCallable;
import static reactor.core.scheduler.Schedulers.boundedElastic;

@Repository
@AllArgsConstructor
public class NotesRepository {
    @Autowired
    private VectorStore vectorStore;

    public Mono<Note> save(String note) {
        return save(randomUUID(), note);
    }

    public Mono<Note> save(UUID id, String note) {
        return fromCallable(() -> {
                Document doc = new Document(id.toString(), note, Collections.emptyMap());
                vectorStore.add(List.of(doc));
                return Note.from(doc);
        }).subscribeOn(boundedElastic());
    }

    public Mono<Note> findById(UUID id) {
        Expression expr = new Expression(EQ,new Filter.Key("docId"), new Filter.Value(id));
        SearchRequest searchRequest = SearchRequest.builder().topK(1).filterExpression(expr).build();
        return fromCallable(() -> Note.from(vectorStore.similaritySearch(searchRequest).getFirst()));
    }

    public Mono<Boolean> deleteById(UUID id) {
        return fromCallable(() -> {
                    vectorStore.delete(List.of(id.toString()));
                    return true;
                }
        ).subscribeOn(boundedElastic());
    }

    public Flux<SearchResult> search(SearchRequest searchRequest) {
        return fromCallable(() -> vectorStore.similaritySearch(searchRequest)
				.stream().map(d -> new SearchResult(Note.from(d), d.getScore())).collect(toSet()))
                .subscribeOn(boundedElastic()).flatMapMany(Flux::fromIterable);
    }
}
