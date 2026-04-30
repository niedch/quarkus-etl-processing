package ai.labs.etl.test;

import io.quarkus.test.junit.QuarkusTestProfile;

import java.util.Map;
import java.util.Set;

public class IntegrationTestProfile implements QuarkusTestProfile {

    @Override
    public Map<String, String> getConfigOverrides() {
        return Map.of(
                "quarkus.langchain4j.pgvector.drop-table-first", "true",
                "quarkus.scheduler.enabled", "false",
                "etl.ingestion.parallel.enabled", "true",
                "etl.ingestion.parallel.batch-size", "16",
                "etl.ingestion.parallel.thread-count", "2",
                "etl.ingestion.parallel.queue-capacity", "5"
        );
    }

    @Override
    public Set<Class<?>> getEnabledAlternatives() {
        return Set.of(StubEmbeddingModel.class);
    }

    @Override
    public String getConfigProfile() {
        return "test";
    }
}
