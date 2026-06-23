/* (c) 2026 alexey-yurganov, MIT License */

package io.github.jroom36.notes;

import lombok.AllArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor;
import org.springframework.ai.rag.generation.augmentation.ContextualQueryAugmenter;
import org.springframework.ai.rag.retrieval.search.VectorStoreDocumentRetriever;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

@Service
@AllArgsConstructor
public class RAGService {

	private VectorStore vectorStore;
	private ChatClient chatClient;
	private CalculatorTools calculatorTools;

	public Mono<String> ask(SearchRequest searchRequest) {
		return Mono.fromCallable(() -> {
			Advisor retrievalAugmentationAdvisor = RetrievalAugmentationAdvisor.builder()
					.documentRetriever(VectorStoreDocumentRetriever.builder()
							.similarityThreshold(searchRequest.getSimilarityThreshold())
							.topK(searchRequest.getTopK())
							.vectorStore(vectorStore)
							.build())
					.queryAugmenter(ContextualQueryAugmenter.builder()
							.allowEmptyContext(true)
							.build())
					.build();

			return chatClient.prompt()
					.advisors(retrievalAugmentationAdvisor)
					.user(searchRequest.getQuery())
					.tools(calculatorTools)
					.call()
					.content();
		}).subscribeOn(Schedulers.boundedElastic());
	}
}
