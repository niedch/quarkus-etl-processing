package ai.labs.etl.ingestion;

import ai.labs.etl.config.ChunkingConfig;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import io.quarkiverse.langchain4j.pgvector.PgVectorEmbeddingStore;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

@ApplicationScoped
public class IngestorProducer {

    @Produces
    @ApplicationScoped
    public EmbeddingStoreIngestor embeddingStoreIngestor(
            PgVectorEmbeddingStore embeddingStore,
            EmbeddingModel embeddingModel,
            ChunkingConfig config) {

        return EmbeddingStoreIngestor.builder()
                .documentSplitter(DocumentSplitters.recursive(config.chunkMaxSize(), config.chunkOverlap()))
                .embeddingModel(embeddingModel)
                .embeddingStore(embeddingStore)
                .build();
    }
}
