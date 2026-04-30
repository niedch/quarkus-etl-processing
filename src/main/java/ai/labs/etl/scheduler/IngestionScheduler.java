package ai.labs.etl.scheduler;

import ai.labs.etl.config.ChunkingConfig;
import ai.labs.etl.ingestion.IngestionResult;
import ai.labs.etl.ingestion.IngestionService;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.nio.file.Paths;

import org.jboss.logging.Logger;

@ApplicationScoped
public class IngestionScheduler {

    private static final Logger LOG = Logger.getLogger(IngestionScheduler.class);

    @Inject
    IngestionService ingestionService;

    @Inject
    ChunkingConfig config;

    @Scheduled(cron = "0 0 2 * * ?")
    public void scheduledIngestion() {
        LOG.info("Starting scheduled document ingestion");

        String defaultPath = config.defaultPath();
        IngestionResult result = ingestionService.ingestDirectory(Paths.get(defaultPath));

        LOG.infof("Scheduled ingestion completed: %s", result.status());
    }
}
