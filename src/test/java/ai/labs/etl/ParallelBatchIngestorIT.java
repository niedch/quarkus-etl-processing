package ai.labs.etl;

import ai.labs.etl.ingestion.IngestionResult;
import ai.labs.etl.ingestion.IngestionService;
import ai.labs.etl.test.IntegrationTestProfile;
import ai.labs.etl.test.PgVectorTestResource;
import ai.labs.etl.vector.VectorStoreService;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
@QuarkusTestResource(PgVectorTestResource.class)
@TestProfile(IntegrationTestProfile.class)
class ParallelBatchIngestorIT {

    @Inject
    IngestionService ingestionService;

    @Inject
    VectorStoreService vectorStoreService;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        vectorStoreService.clear();
    }

    @AfterEach
    void tearDown() {
        vectorStoreService.clear();
    }

    @Test
    void ingestMultipleFiles_parallel_processesAllChunks() throws IOException {
        for (int i = 1; i <= 5; i++) {
            Files.writeString(tempDir.resolve("doc-" + i + ".txt"),
                    "Document " + i + " contains information about topic " + i
                            + ". This is a detailed document covering various aspects of the subject matter "
                            + "with multiple paragraphs and comprehensive analysis of the topic at hand.");
        }

        IngestionResult result = ingestionService.ingestDirectory(tempDir);

        assertEquals(5, result.documentsProcessed());
        assertEquals("Success", result.status());
    }

    @Test
    void ingestLargeContent_parallel_chunksCorrectly() throws IOException {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 20; i++) {
            sb.append("Paragraph ").append(i).append(": ")
                    .append("This is a substantial paragraph that discusses various important concepts. ")
                    .append("It covers machine learning, artificial intelligence, and data science. ")
                    .append("The paragraph is long enough to trigger chunking by the document splitter. ");
        }
        Files.writeString(tempDir.resolve("large-doc.txt"), sb.toString());

        IngestionResult result = ingestionService.ingestDirectory(tempDir);

        assertEquals(1, result.documentsProcessed());
        assertEquals("Success", result.status());
    }

    @Test
    void ingestAndSearch_parallel_producesSearchableEmbeddings() throws IOException {
        Files.writeString(tempDir.resolve("k8s.txt"),
                "Kubernetes is a container orchestration platform. "
                        + "It automates deployment, scaling, and management of containerized applications. "
                        + "Kubernetes uses pods as the smallest deployable units.");

        Files.writeString(tempDir.resolve("docker.txt"),
                "Docker is a platform for building and running containerized applications. "
                        + "Docker containers package applications with their dependencies. "
                        + "Docker images are built from Dockerfiles.");

        IngestionResult result = ingestionService.ingestDirectory(tempDir);
        assertEquals(2, result.documentsProcessed());

        var results = vectorStoreService.findRelevant("container orchestration", 5, 0.0);
        assertFalse(results.isEmpty());
    }

    @Test
    void ingest_emptyDirectory_returnsNoDocuments() {
        IngestionResult result = ingestionService.ingestDirectory(tempDir);

        assertEquals(0, result.documentsProcessed());
        assertEquals("No documents found", result.status());
    }

    @Test
    void ingestSingleDocument_parallel_processesSuccessfully() throws IOException {
        Path testFile = tempDir.resolve("single-parallel.txt");
        Files.writeString(testFile, "Single document test for parallel ingestion pipeline. "
                + "This document covers distributed systems and parallel processing patterns.");

        IngestionResult result = ingestionService.ingestDocument(testFile);

        assertEquals(1, result.documentsProcessed());
        assertEquals("Success", result.status());
    }
}
