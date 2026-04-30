package ai.labs.etl.ingestion;

import dev.langchain4j.data.segment.TextSegment;

import java.util.List;

public record ChunkBatch(List<TextSegment> chunks) {

    public static final ChunkBatch POISON_PILL = new ChunkBatch(List.of());
}
