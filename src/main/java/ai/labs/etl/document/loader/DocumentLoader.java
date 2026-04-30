package ai.labs.etl.document.loader;

import dev.langchain4j.data.document.Document;

import java.nio.file.Path;
import java.util.List;

public interface DocumentLoader {

    List<Document> loadDocuments(Path directoryPath);

    Document loadDocument(Path filePath);
}
