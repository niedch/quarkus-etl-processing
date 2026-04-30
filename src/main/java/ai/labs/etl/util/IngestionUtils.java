package ai.labs.etl.util;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

public final class IngestionUtils {

    private static final List<String> SUPPORTED_EXTENSIONS = Arrays.asList(
            "pdf", "txt", "md", "docx", "doc", "html", "htm", "csv", "json"
    );

    private IngestionUtils() {
    }

    public static boolean isSupportedFile(Path path) {
        if (path == null) {
            return false;
        }
        String fileName = path.getFileName().toString().toLowerCase();
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex == -1) {
            return false;
        }
        String extension = fileName.substring(dotIndex + 1);
        return SUPPORTED_EXTENSIONS.contains(extension);
    }

    public static String getFileExtension(Path path) {
        String fileName = path.getFileName().toString();
        int dotIndex = fileName.lastIndexOf('.');
        return dotIndex == -1 ? "" : fileName.substring(dotIndex + 1).toLowerCase();
    }

    public static String formatDuration(long millis) {
        if (millis < 1000) {
            return millis + "ms";
        }
        double seconds = millis / 1000.0;
        return String.format("%.1fs", seconds);
    }
}
