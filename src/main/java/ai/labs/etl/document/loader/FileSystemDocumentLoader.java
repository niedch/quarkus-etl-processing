package ai.labs.etl.document.loader;

import ai.labs.etl.exception.IngestionException;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.parser.apache.tika.ApacheTikaDocumentParser;
import org.jboss.logging.Logger;

import jakarta.enterprise.context.ApplicationScoped;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

@ApplicationScoped
public class FileSystemDocumentLoader implements DocumentLoader {

    private static final Logger LOG = Logger.getLogger(FileSystemDocumentLoader.class);

    private static final List<String> SUPPORTED_EXTENSIONS = List.of(
            ".pdf", ".txt", ".md", ".docx", ".doc", ".html", ".htm", ".csv", ".json"
    );

    @Override
    public List<Document> loadDocuments(Path directoryPath) {
        if (!Files.exists(directoryPath)) {
            throw new IngestionException("Directory does not exist: " + directoryPath);
        }

        if (!Files.isDirectory(directoryPath)) {
            throw new IngestionException("Path is not a directory: " + directoryPath);
        }

        List<Document> documents = new ArrayList<>();
        ApacheTikaDocumentParser parser = new ApacheTikaDocumentParser();

        try (Stream<Path> paths = Files.list(directoryPath)) {
            List<Path> supportedFiles = paths
                    .filter(Files::isRegularFile)
                    .filter(p -> isSupportedFile(p))
                    .toList();

            LOG.infof("Found %d supported document(s) in %s", supportedFiles.size(), directoryPath);

            for (Path file : supportedFiles) {
                try {
                    Document doc = loadDocument(file);
                    if (doc != null) {
                        documents.add(doc);
                    }
                } catch (Exception e) {
                    LOG.warnf(e, "Failed to load document: %s", file);
                }
            }
        } catch (IOException e) {
            throw new IngestionException("Failed to read directory: " + directoryPath, e);
        }

        LOG.infof("Successfully loaded %d document(s)", documents.size());
        return documents;
    }

    @Override
    public Document loadDocument(Path filePath) {
        if (!Files.exists(filePath)) {
            throw new IngestionException("File does not exist: " + filePath);
        }

        try {
            ApacheTikaDocumentParser parser = new ApacheTikaDocumentParser();
            Document document = dev.langchain4j.data.document.loader.FileSystemDocumentLoader.loadDocument(filePath, parser);
            LOG.debugf("Loaded document: %s", filePath.getFileName());
            return document;
        } catch (Exception e) {
            throw new IngestionException("Failed to load document: " + filePath, e);
        }
    }

    private boolean isSupportedFile(Path path) {
        String fileName = path.getFileName().toString().toLowerCase();
        return SUPPORTED_EXTENSIONS.stream().anyMatch(fileName::endsWith);
    }
}
