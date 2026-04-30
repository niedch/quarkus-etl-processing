package ai.labs.etl.document.model;

import java.nio.file.Path;
import java.time.LocalDateTime;

public record DocumentMetadata(
        String fileName,
        Path filePath,
        long fileSize,
        String mimeType,
        LocalDateTime loadedAt
) {
    public static DocumentMetadata from(Path path, String mimeType) {
        return new DocumentMetadata(
                path.getFileName().toString(),
                path,
                path.toFile().length(),
                mimeType,
                LocalDateTime.now()
        );
    }
}
