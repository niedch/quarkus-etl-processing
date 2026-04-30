package ai.labs.etl.ingestion;

import ai.labs.etl.config.ChunkingConfig;
import dev.langchain4j.data.document.DocumentSplitter;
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
    public DocumentSplitter documentSplitter(ChunkingConfig config) {
        return DocumentSplitters.recursive(config.chunkMaxSize(), config.chunkOverlap());
    }

    @Produces
    @ApplicationScoped
    public EmbeddingStoreIngestor embeddingStoreIngestor(
            PgVectorEmbeddingStore embeddingStore,
            EmbeddingModel embeddingModel,
            DocumentSplitter documentSplitter) {

        return EmbeddingStoreIngestor.builder()
                .documentSplitter(documentSplitter)
                .embeddingModel(embeddingModel)
                .embeddingStore(embeddingStore)
                .build();
    }
}
