package ai.labs.etl.ingestion;

public record IngestionResult(
        int documentsProcessed,
        long durationMs,
        String status
) {}
