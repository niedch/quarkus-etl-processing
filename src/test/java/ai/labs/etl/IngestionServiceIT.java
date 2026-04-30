package ai.labs.etl;

import ai.labs.etl.ingestion.IngestionResult;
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
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
@QuarkusTestResource(PgVectorTestResource.class)
@TestProfile(IntegrationTestProfile.class)
class IngestionServiceIT {

    @Inject
    IngestionService ingestionService;

    @Inject
    VectorStoreService vectorStoreService;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() throws IOException {
        vectorStoreService.clear();
    }

    @AfterEach
    void tearDown() {
        vectorStoreService.clear();
    }

    @Test
    void ingestDirectory_withTextFile_processesSuccessfully() throws IOException {
        Path testFile = tempDir.resolve("test-document.txt");
        Files.writeString(testFile, "This is a test document about machine learning algorithms. "
                + "Machine learning is a subset of artificial intelligence that allows systems to learn from data.");

        IngestionResult result = ingestionService.ingestDirectory(tempDir);

        assertEquals(1, result.documentsProcessed());
        assertEquals("Success", result.status());
        assertTrue(result.durationMs() >= 0);
    }

    @Test
    void ingestDirectory_withMultipleFiles_processesAll() throws IOException {
        Files.writeString(tempDir.resolve("doc1.txt"), "Document one about neural networks and deep learning.");
        Files.writeString(tempDir.resolve("doc2.txt"), "Document two about natural language processing and transformers.");
        Files.writeString(tempDir.resolve("doc3.txt"), "Document three about computer vision and image recognition.");

        IngestionResult result = ingestionService.ingestDirectory(tempDir);

        assertEquals(3, result.documentsProcessed());
        assertEquals("Success", result.status());
    }

    @Test
    void ingestDirectory_withMarkdownFile_processesSuccessfully() throws IOException {
        Path mdFile = tempDir.resolve("readme.md");
        Files.writeString(mdFile, "# Introduction\n\nThis is a markdown document about **vector databases**.\n\n## Section\n\nVector databases store embeddings.");

        IngestionResult result = ingestionService.ingestDirectory(mdFile.getParent());

        assertEquals(1, result.documentsProcessed());
        assertEquals("Success", result.status());
    }

    @Test
    void ingestDirectory_emptyDirectory_returnsNoDocumentsFound() {
        IngestionResult result = ingestionService.ingestDirectory(tempDir);

        assertEquals(0, result.documentsProcessed());
        assertEquals("No documents found", result.status());
    }

    @Test
    void ingestDirectory_nonExistentPath_throwsException() {
        assertThrows(Exception.class, () ->
                ingestionService.ingestDirectory(Path.of("/nonexistent/path/12345")));
    }

    @Test
    void ingestDocument_singleFile_processesSuccessfully() throws IOException {
        Path testFile = tempDir.resolve("single-doc.txt");
        Files.writeString(testFile, "This is a single document about distributed systems and microservices.");

        IngestionResult result = ingestionService.ingestDocument(testFile);

        assertEquals(1, result.documentsProcessed());
        assertEquals("Success", result.status());
    }

    @Test
    void ingestAndSearch_fullE2E_pipelineWorks() throws IOException {
        Path testFile = tempDir.resolve("search-test.txt");
        Files.writeString(testFile, "Kubernetes is a container orchestration platform. "
                + "It automates deployment, scaling, and management of containerized applications. "
                + "Docker containers are the basic unit of deployment in Kubernetes.");

        IngestionResult result = ingestionService.ingestDocument(testFile);
        assertEquals(1, result.documentsProcessed());

        var searchResults = vectorStoreService.findRelevant("container orchestration", 5, 0.0);
        assertFalse(searchResults.isEmpty(), "Search should return results for ingested content");
    }

    @Test
    void ingestDirectory_ignoresUnsupportedFiles() throws IOException {
        Files.writeString(tempDir.resolve("document.txt"), "Valid text content about data pipelines.");
        Files.writeString(tempDir.resolve("image.xyz"), "Invalid file content");

        IngestionResult result = ingestionService.ingestDirectory(tempDir);

        assertEquals(1, result.documentsProcessed());
        assertEquals("Success", result.status());
    }
}