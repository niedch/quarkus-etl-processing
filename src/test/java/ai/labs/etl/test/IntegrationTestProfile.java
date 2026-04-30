package ai.labs.etl.test;

import io.quarkus.test.junit.QuarkusTestProfile;

import java.util.Map;
import java.util.Set;

public class IntegrationTestProfile implements QuarkusTestProfile {

    @Override
    public Map<String, String> getConfigOverrides() {
        return Map.of(
                "quarkus.langchain4j.pgvector.drop-table-first", "true",
                "quarkus.scheduler.enabled", "false"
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