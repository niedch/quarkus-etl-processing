package ai.labs.etl.test;

import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.util.Map;

public class PgVectorTestResource implements QuarkusTestResourceLifecycleManager {

    private PostgreSQLContainer<?> pgVector;

    @Override
    public Map<String, String> start() {
        String dockerApiVersion = System.getenv("DOCKER_API_VERSION");
        if (dockerApiVersion == null || dockerApiVersion.isBlank()) {
            System.setProperty("DOCKER_API_VERSION", "1.40");
        }

        pgVector = new PostgreSQLContainer<>(
                DockerImageName.parse("pgvector/pgvector:pg16")
                        .asCompatibleSubstituteFor("postgres")
        )
                .withDatabaseName("etl_vector_db")
                .withUsername("postgres")
                .withPassword("postgres");

        pgVector.start();

        try {
            pgVector.execInContainer("psql", "-U", "postgres", "-d", "etl_vector_db",
                    "-c", "CREATE EXTENSION IF NOT EXISTS vector;");
        } catch (Exception e) {
            throw new RuntimeException("Failed to create pgvector extension", e);
        }

        String jdbcUrl = pgVector.getJdbcUrl() + "&currentSchema=public";
        return Map.of(
                "quarkus.datasource.jdbc.url", jdbcUrl,
                "quarkus.datasource.username", pgVector.getUsername(),
                "quarkus.datasource.password", pgVector.getPassword(),
                "quarkus.datasource.db-kind", "postgresql"
        );
    }

    @Override
    public void stop() {
        if (pgVector != null) {
            pgVector.stop();
        }
    }
}