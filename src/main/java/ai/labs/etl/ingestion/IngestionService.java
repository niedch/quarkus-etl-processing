package ai.labs.etl.ingestion;

import ai.labs.etl.document.loader.DocumentLoader;
import ai.labs.etl.exception.IngestionException;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import org.jboss.logging.Logger;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.nio.file.Path;
import java.util.List;

@ApplicationScoped
public class IngestionService {

    private static final Logger LOG = Logger.getLogger(IngestionService.class);

    @Inject
    EmbeddingStoreIngestor ingestor;

    @Inject
    DocumentLoader documentLoader;

    public IngestionResult ingestDirectory(Path directoryPath) {
        long startTime = System.currentTimeMillis();

        LOG.infof("Starting ingestion from directory: %s", directoryPath);

        List<Document> documents = documentLoader.loadDocuments(directoryPath);

        if (documents.isEmpty()) {
            LOG.warn("No documents found for ingestion");
            return new IngestionResult(0, 0, "No documents found");
        }

        try {
            ingestor.ingest(documents);
        } catch (Exception e) {
            LOG.errorf(e, "Failed to ingest documents");
            throw new IngestionException("Failed to process documents", e);
        }

        long durationMs = System.currentTimeMillis() - startTime;
        LOG.infof("Ingestion completed: %d documents in %d ms", documents.size(), durationMs);

        return new IngestionResult(documents.size(), durationMs, "Success");
    }

    public IngestionResult ingestDocument(Path filePath) {
        long startTime = System.currentTimeMillis();

        LOG.infof("Starting ingestion of single document: %s", filePath);

        Document document = documentLoader.loadDocument(filePath);

        try {
            ingestor.ingest(List.of(document));
        } catch (Exception e) {
            LOG.errorf(e, "Failed to ingest document");
            throw new IngestionException("Failed to process document", e);
        }

        long durationMs = System.currentTimeMillis() - startTime;
        LOG.infof("Document ingestion completed in %d ms", durationMs);

        return new IngestionResult(1, durationMs, "Success");
    }
}
