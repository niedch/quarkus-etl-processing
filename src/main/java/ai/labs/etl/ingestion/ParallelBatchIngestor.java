package ai.labs.etl.ingestion;

import ai.labs.etl.config.ParallelIngestionConfig;
import ai.labs.etl.exception.IngestionException;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.output.Response;
import dev.langchain4j.store.embedding.EmbeddingStore;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;

@ApplicationScoped
public class ParallelBatchIngestor {

    private static final Logger LOG = Logger.getLogger(ParallelBatchIngestor.class);

    @Inject
    DocumentSplitter documentSplitter;

    @Inject
    EmbeddingModel embeddingModel;

    @Inject
    EmbeddingStore<TextSegment> embeddingStore;

    @Inject
    ParallelIngestionConfig config;

    public int ingest(List<Document> documents) {
        long startTime = System.currentTimeMillis();

        List<TextSegment> allChunks = documentSplitter.splitAll(documents);
        if (allChunks.isEmpty()) {
            LOG.warn("No chunks produced from documents");
            return 0;
        }

        int totalChunks = allChunks.size();
        int batchSize = Math.min(config.batchSize(), totalChunks);
        List<List<TextSegment>> batches = partition(allChunks, batchSize);

        LOG.infof("Parallel ingestion: %d chunks in %d batches (batch-size=%d, threads=%d, queue=%d)",
                totalChunks, batches.size(), batchSize, config.threadCount(), config.queueCapacity());

        BlockingQueue<ChunkBatch> queue = new LinkedBlockingQueue<>(config.queueCapacity());

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<?>> consumers = new ArrayList<>();
            for (int i = 0; i < config.threadCount(); i++) {
                consumers.add(executor.submit(() -> consume(queue)));
            }

            for (List<TextSegment> batch : batches) {
                queue.put(new ChunkBatch(batch));
            }

            for (int i = 0; i < config.threadCount(); i++) {
                queue.put(ChunkBatch.POISON_PILL);
            }

            for (Future<?> consumer : consumers) {
                consumer.get();
            }
        } catch (Exception e) {
            throw new IngestionException("Parallel ingestion failed", e);
        }

        long durationMs = System.currentTimeMillis() - startTime;
        LOG.infof("Parallel ingestion completed: %d chunks in %d ms (%.1f chunks/sec)",
                totalChunks, durationMs, (totalChunks * 1000.0) / Math.max(durationMs, 1));

        return totalChunks;
    }

    private void consume(BlockingQueue<ChunkBatch> queue) {
        try {
            while (true) {
                ChunkBatch batch = queue.take();
                if (batch == ChunkBatch.POISON_PILL) {
                    break;
                }

                Response<List<Embedding>> response = embeddingModel.embedAll(batch.chunks());
                List<Embedding> embeddings = response.content();
                embeddingStore.addAll(embeddings, batch.chunks());

                LOG.debugf("Stored batch of %d chunks", batch.chunks().size());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IngestionException("Consumer thread interrupted", e);
        } catch (Exception e) {
            throw new IngestionException("Batch processing failed", e);
        }
    }

    private <T> List<List<T>> partition(List<T> list, int size) {
        List<List<T>> partitions = new ArrayList<>();
        for (int i = 0; i < list.size(); i += size) {
            partitions.add(list.subList(i, Math.min(i + size, list.size())));
        }
        return partitions;
    }
}
