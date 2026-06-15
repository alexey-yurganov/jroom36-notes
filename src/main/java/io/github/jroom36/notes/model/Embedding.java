/* (c) 2026 alexey-yurganov, MIT License */

package io.github.jroom36.notes.model;

import java.util.ArrayList;
import java.util.List;

import tools.jackson.databind.JsonNode;

public record Embedding(List<Float> vector) {
	private static final String EMBEDDING_FIELD = "embedding";

	public static Embedding parseEmbedding(JsonNode response) {
		JsonNode embedding = response.get(EMBEDDING_FIELD);
		if (embedding == null || !embedding.isArray()) {
			throw new RuntimeException("Invalid embedding response from Ollama");
		}
		List<Float> vector = new ArrayList<>(embedding.size());
		for (JsonNode n : embedding) {
			vector.add(n.floatValue());
		}
		return new Embedding(vector);
	}

}
