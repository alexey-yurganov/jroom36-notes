package io.github.jroom36.notes.client;

import io.github.jroom36.notes.config.QdrantConfig;
import io.github.jroom36.notes.model.NoteDocument;
import io.github.jroom36.notes.model.SearchResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class QdrantClient {

    private static final String COLLECTION = "notes";

    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    public QdrantClient(WebClient.Builder webClientBuilder, ObjectMapper objectMapper, QdrantConfig qdrantConfig) {
        this.objectMapper = objectMapper;
        String baseUrl = String.format("http://%s:%d", qdrantConfig.getHost(), qdrantConfig.getPort());
        this.webClient = webClientBuilder.baseUrl(baseUrl).build();
    }

    public Mono<Void> upsertPoint(NoteDocument doc) {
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
                .uri("/collections/{collection}/points", COLLECTION)
                .bodyValue(body)
                .retrieve()
                .bodyToMono(String.class)
                .then();
    }

    public Mono<NoteDocument> getPoint(String id) {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("with_vector", true);
        body.put("with_payload", true);
        ArrayNode ids = body.putArray("ids");
        ids.add(id);

        return webClient.post()
                .uri("/collections/{collection}/points", COLLECTION)
                .bodyValue(body)
                .retrieve()
                .bodyToMono(JsonNode.class)
                .flatMap(response -> {
                    JsonNode result = response.at("/result");
                    if (result == null || result.isMissingNode() || !result.isArray() || result.isEmpty()) {
                        return Mono.empty();
                    }
                    return Mono.just(parsePoint(result.get(0)));
                });
    }

    public Flux<NoteDocument> getAllPoints(int limit, String lastId) {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("limit", limit);
        if (lastId != null && !lastId.isEmpty()) {
            body.put("offset", lastId);
        }
        body.put("with_vector", false);
        body.put("with_payload", true);

        return webClient.post()
                .uri("/collections/{collection}/points/scroll", COLLECTION)
                .bodyValue(body)
                .retrieve()
                .bodyToMono(JsonNode.class)
                .flatMapMany(response -> {
                    JsonNode points = response.at("/result/points");
                    if (points == null || points.isMissingNode()) {
                        return Flux.empty();
                    }
                    return Flux.fromIterable(points::iterator)
                            .map(this::parsePoint);
                });
    }

    public Mono<Void> deletePoint(String id) {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("wait", true);
        ArrayNode points = body.putArray("points");
        points.add(id);

        return webClient.post()
                .uri("/collections/{collection}/points/delete", COLLECTION)
                .bodyValue(body)
                .retrieve()
                .bodyToMono(String.class)
                .then();
    }

    public Flux<SearchResult> searchPoints(List<Float> vector, int limit) {
        return doSearch(vector, 0.0, limit);
    }

    public Flux<SearchResult> searchPointsWithThreshold(List<Float> vector, float threshold, int limit) {
        return doSearch(vector, threshold, limit);
    }

    private Flux<SearchResult> doSearch(List<Float> vector, double threshold, int limit) {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("limit", limit);
        body.put("with_vector", false);
        body.put("with_payload", true);
        body.put("score_threshold", threshold);
        ArrayNode vectorArr = body.putArray("vector");
        vector.forEach(vectorArr::add);

        return webClient.post()
                .uri("/collections/{collection}/points/search", COLLECTION)
                .bodyValue(body)
                .retrieve()
                .bodyToMono(JsonNode.class)
                .flatMapMany(response -> {
                    JsonNode results = response.get("result");
                    if (results == null || results.isMissingNode()) {
                        return Flux.empty();
                    }
                    return Flux.fromIterable(results::iterator)
                            .map(this::parseSearchResult);
                });
    }

    private NoteDocument parsePoint(JsonNode point) {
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

    private SearchResult parseSearchResult(JsonNode result) {
        SearchResult sr = new SearchResult();
        sr.setScore(result.get("score").asDouble());
        NoteDocument doc = parsePoint(result);
        sr.setNote(doc.toNote());
        return sr;
    }
}
