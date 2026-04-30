package ai.labs.etl;

import ai.labs.etl.test.IntegrationTestProfile;
import ai.labs.etl.test.PgVectorTestResource;
import ai.labs.etl.vector.VectorStoreService;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
@QuarkusTestResource(PgVectorTestResource.class)
@TestProfile(IntegrationTestProfile.class)
class IngestionResourceIT {

    @Inject
    VectorStoreService vectorStoreService;

    @TempDir
    Path tempDir;

    @BeforeEach
    void cleanUp() {
        vectorStoreService.clear();
    }

    @Test
    void triggerIngestion_missingPathParam_returns400() {
        given()
                .when()
                .post("/ingest")
                .then()
                .statusCode(400)
                .body(containsString("Missing"));
    }

    @Test
    void triggerIngestion_blankPathParam_returns400() {
        given()
                .queryParam("path", "   ")
                .when()
                .post("/ingest")
                .then()
                .statusCode(400);
    }

    @Test
    void triggerIngestion_withValidPath_ingestsDocuments() throws IOException {
        Path subDir = tempDir.resolve("ingest-test");
        Files.createDirectories(subDir);
        Files.writeString(subDir.resolve("api-test.txt"), "This is an API test document about REST endpoints.");

        given()
                .queryParam("path", subDir.toString())
                .when()
                .post("/ingest")
                .then()
                .statusCode(200)
                .body("documentsProcessed", greaterThanOrEqualTo(1))
                .body("status", equalTo("Success"));

        vectorStoreService.clear();
    }

    @Test
    void ingestSingleDocument_missingPathParam_returns400() {
        given()
                .when()
                .post("/ingest/document")
                .then()
                .statusCode(400);
    }

    @Test
    void ingestSingleDocument_withValidPath_ingestsDocument() throws IOException {
        Path testFile = tempDir.resolve("single-api-test.txt");
        Files.writeString(testFile, "Single document API test about microservices architecture.");

        try {
            given()
                    .queryParam("path", testFile.toString())
                    .when()
                    .post("/ingest/document")
                    .then()
                    .statusCode(200)
                    .body("documentsProcessed", equalTo(1))
                    .body("status", equalTo("Success"));
        } finally {
            vectorStoreService.clear();
        }
    }

    @Test
    void triggerIngestion_emptyDirectory_returnsNoDocuments() throws IOException {
        Path emptyDir = tempDir.resolve("empty-dir");
        Files.createDirectories(emptyDir);

        given()
                .queryParam("path", emptyDir.toString())
                .when()
                .post("/ingest")
                .then()
                .statusCode(200)
                .body("documentsProcessed", equalTo(0))
                .body("status", equalTo("No documents found"));
    }
}