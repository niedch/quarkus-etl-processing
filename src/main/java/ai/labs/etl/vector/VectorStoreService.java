package ai.labs.etl.vector;

import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingSearchResult;
import dev.langchain4j.store.embedding.EmbeddingStore;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;

import java.util.List;

@ApplicationScoped
public class VectorStoreService {

    private static final Logger LOG = Logger.getLogger(VectorStoreService.class);

    private static final int DEFAULT_MAX_RESULTS = 10;
    private static final double DEFAULT_MIN_SCORE = 0.7;

    @Inject
    EmbeddingStore<TextSegment> embeddingStore;

    @Inject
    EmbeddingModel embeddingModel;

    public List<EmbeddingMatch<TextSegment>> findRelevant(String query) {
        return findRelevant(query, DEFAULT_MAX_RESULTS, DEFAULT_MIN_SCORE);
    }

    public List<EmbeddingMatch<TextSegment>> findRelevant(String query, int maxResults, double minScore) {
        LOG.debugf("Searching for relevant embeddings: query='%s', maxResults=%d, minScore=%.2f",
                query, maxResults, minScore);

        Embedding queryEmbedding = embeddingModel.embed(query).content();

        EmbeddingSearchRequest request = EmbeddingSearchRequest.builder()
                .queryEmbedding(queryEmbedding)
                .maxResults(maxResults)
                .minScore(minScore)
                .build();

        EmbeddingSearchResult<TextSegment> result = embeddingStore.search(request);

        LOG.debugf("Found %d relevant embedding(s)", result.matches().size());
        return result.matches();
    }

    public void clear() {
        embeddingStore.removeAll();
        LOG.info("Cleared all embeddings from store");
    }
}
