package ai.labs.etl.config;

import io.smallrye.config.ConfigMapping;

@ConfigMapping(prefix = "etl.ingestion")
public interface ChunkingConfig {

    String defaultPath();

    int chunkMaxSize();

    int chunkOverlap();
}
