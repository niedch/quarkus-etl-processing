package ai.labs.etl;

import ai.labs.etl.ingestion.IngestionService;
import ai.labs.etl.test.IntegrationTestProfile;
import ai.labs.etl.test.PgVectorTestResource;
import ai.labs.etl.vector.VectorStoreService;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
@QuarkusTestResource(PgVectorTestResource.class)
@TestProfile(IntegrationTestProfile.class)
class VectorStoreServiceIT {

    @Inject
    IngestionService ingestionService;

    @Inject
    VectorStoreService vectorStoreService;

    @BeforeEach
    void setUp() {
        vectorStoreService.clear();
    }

    @AfterEach
    void tearDown() {
        vectorStoreService.clear();
    }

    @Test
    void findRelevant_afterIngestion_returnsResults() throws IOException {
        Path tempDir = Files.createTempDirectory("vector-test");
        try {
            Files.writeString(tempDir.resolve("search-doc.txt"),
                    "PostgreSQL is a powerful relational database. "
                            + "It supports advanced data types like JSONB, arrays, and full-text search. "
                            + "With the pgvector extension, PostgreSQL can also store and query vector embeddings.");

            ingestionService.ingestDirectory(tempDir);

            var results = vectorStoreService.findRelevant("vector database embeddings", 5, 0.0);

            assertFalse(results.isEmpty(), "Should find relevant embeddings after ingestion");
        } finally {
            Files.walk(tempDir).forEach(p -> p.toFile().delete());
            tempDir.toFile().delete();
        }
    }

    @Test
    void findRelevant_withNoIngestedData_returnsEmptyResults() {
        var results = vectorStoreService.findRelevant("anything at all", 5, 0.0);

        assertTrue(results.isEmpty(), "Should return empty results when no data is ingested");
    }

    @Test
    void findRelevant_withMaxResults_limitsReturnedResults() throws IOException {
        Path tempDir = Files.createTempDirectory("vector-limit-test");
        try {
            Files.writeString(tempDir.resolve("doc1.txt"), "Quantum computing uses quantum bits called qubits for computation.");
            Files.writeString(tempDir.resolve("doc2.txt"), "Cloud computing provides on-demand delivery of IT resources over the internet.");
            Files.writeString(tempDir.resolve("doc3.txt"), "Edge computing processes data closer to where it is generated.");

            ingestionService.ingestDirectory(tempDir);

            var results = vectorStoreService.findRelevant("computing", 2, 0.0);

            assertTrue(results.size() <= 2, "Should return at most maxResults items");
        } finally {
            Files.walk(tempDir).forEach(p -> p.toFile().delete());
            tempDir.toFile().delete();
        }
    }

    @Test
    void clear_removesAllEmbeddings() throws IOException {
        Path tempDir = Files.createTempDirectory("vector-clear-test");
        try {
            Files.writeString(tempDir.resolve("clear-doc.txt"), "Test document for clearing the vector store.");

            ingestionService.ingestDirectory(tempDir);

            var resultsBefore = vectorStoreService.findRelevant("test", 5, 0.0);
            assertFalse(resultsBefore.isEmpty(), "Should have results before clearing");

            vectorStoreService.clear();

            var resultsAfter = vectorStoreService.findRelevant("test", 5, 0.0);
            assertTrue(resultsAfter.isEmpty(), "Should have no results after clearing");
        } finally {
            Files.walk(tempDir).forEach(p -> p.toFile().delete());
            tempDir.toFile().delete();
        }
    }
}