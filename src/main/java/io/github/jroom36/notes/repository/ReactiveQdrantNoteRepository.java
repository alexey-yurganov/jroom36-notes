/* (c) 2026 alexey-yurganov, MIT License */

package io.github.jroom36.notes.repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import io.github.jroom36.notes.config.QdrantConfig;
import io.github.jroom36.notes.model.NoteDocument;
import io.github.jroom36.notes.model.SearchRequest;
import io.github.jroom36.notes.model.SearchResult;
import org.springframework.stereotype.Repository;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

@Repository
public class ReactiveQdrantNoteRepository {
    private final WebClient webClient;
    private final ObjectMapper objectMapper;
    private final String collection;

    public ReactiveQdrantNoteRepository(
            WebClient.Builder webClientBuilder, ObjectMapper objectMapper, QdrantConfig qdrantConfig) {
        this.collection = qdrantConfig.collection();
        this.objectMapper = objectMapper;
        this.webClient = webClientBuilder.baseUrl(qdrantConfig.buildBaseUrl()).build();
    }

    public Mono<Void> save(NoteDocument doc) {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("wait", true);
        ArrayNode points = body.putArray("points");
        ObjectNode point = points.addObject();
        point.put("id", doc.getId());
        ArrayNode vector = point.putArray("vector");
        doc.getVector().forEach(vector::add);
        ObjectNode payload = point.putObject("payload");
        doc.getPayload().forEach((k, v) -> {
            if (v instanceof String s) {
                payload.put(k, s);
            }
        });

        return webClient.put()
                .uri("/collections/{collection}/points", collection)
                .bodyValue(body)
                .retrieve()
                .bodyToMono(String.class)
                .then();
    }

    public Mono<NoteDocument> findById(String id) {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("with_vector", true);
        body.put("with_payload", true);
        ArrayNode ids = body.putArray("ids");
        ids.add(id);

        return webClient.post()
                .uri("/collections/{collection}/points", collection)
                .bodyValue(body)
                .retrieve()
                .bodyToMono(JsonNode.class)
                .flatMap(response -> {
                    JsonNode result = response.at("/result");
                    if (result == null || result.isMissingNode() || !result.isArray() || result.isEmpty()) {
                        return Mono.empty();
                    }
                    return Mono.just(parseNoteDocument(result.get(0)));
                });
    }

    public Flux<NoteDocument> findAll(int limit, String lastId) {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("limit", limit);
        if (lastId != null && !lastId.isEmpty()) {
            body.put("offset", lastId);
        }
        body.put("with_vector", false);
        body.put("with_payload", true);

        return webClient.post()
                .uri("/collections/{collection}/points/scroll", collection)
                .bodyValue(body)
                .retrieve()
                .bodyToMono(JsonNode.class)
                .flatMapMany(response -> {
                    JsonNode points = response.at("/result/points");
                    if (points == null || points.isMissingNode()) {
                        return Flux.empty();
                    }
                    return Flux.fromIterable(points::iterator)
                            .map(this::parseNoteDocument);
                });
    }

    public Mono<Void> deleteById(String id) {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("wait", true);
        ArrayNode points = body.putArray("points");
        points.add(id);

        return webClient.post()
                .uri("/collections/{collection}/points/delete", collection)
                .bodyValue(body)
                .retrieve()
                .bodyToMono(String.class)
                .then();
    }

    public Flux<SearchResult> search(SearchRequest searchRequest) {
        return webClient.post()
                .uri("/collections/{collection}/points/search", collection)
                .bodyValue(createSearchRequestBody(searchRequest))
                .retrieve()
                .bodyToMono(JsonNode.class)
                .flatMapMany(this::parseSearchResult);
    }

    private Flux<SearchResult> parseSearchResult(JsonNode response) {
        return Mono.justOrEmpty(response.get("result"))
                .filter(node -> !node.isMissingNode())
                .flatMapMany(node -> Flux.fromIterable(node::iterator))
                .map(node ->
                        new SearchResult(parseNoteDocument(node).toNote(), node.get("score").asDouble()));
    }

    private ObjectNode createSearchRequestBody(SearchRequest searchRequest) {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("limit", searchRequest.limit());
        body.put("with_vector", false);
        body.put("with_payload", true);
        body.put("score_threshold", searchRequest.threshold());

        ArrayNode vectorArr = body.putArray("vector");

        searchRequest.embedding().vector().forEach(vectorArr::add);

        return body;
    }

    private NoteDocument parseNoteDocument(JsonNode point) {
        NoteDocument doc = new NoteDocument();
        doc.setId(point.get("id").asString());

        if (point.has("vector")) {
            JsonNode vectorNode = point.get("vector");
            List<Float> vector = new ArrayList<>(vectorNode.size());
            for (JsonNode n : vectorNode) {
                vector.add((float) n.asDouble());
            }
            doc.setVector(vector);
        }

        if (point.has("payload")) {
            Map<String, Object> payload = new HashMap<>();
            JsonNode payloadNode = point.get("payload");
            for (String field : payloadNode.propertyNames()) {
                JsonNode value = payloadNode.get(field);
                if (value.isString()) {
                    payload.put(field, value.asString());
                } else if (value.isNumber()) {
                    payload.put(field, value.asDouble());
                } else if (value.isBoolean()) {
                    payload.put(field, value.asBoolean());
                }
            }
            doc.setPayload(payload);
        }

        return doc;
    }
}
