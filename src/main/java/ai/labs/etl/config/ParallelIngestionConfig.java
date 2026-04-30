package ai.labs.etl.config;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

@ConfigMapping(prefix = "etl.ingestion.parallel")
public interface ParallelIngestionConfig {

    @WithDefault("false")
    boolean enabled();

    @WithDefault("32")
    int batchSize();

    @WithDefault("4")
    int threadCount();

    @WithDefault("10")
    int queueCapacity();
}
