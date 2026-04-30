# Quarkus ETL Pipeline Implementation Plan  
**Using Google Gemini Embeddings + PostgreSQL pgvector**

**Version**: 1.0  
**Objective**: Build a clean, maintainable, and production-ready ETL pipeline in Quarkus that extracts documents, transforms them (chunking + embedding with **Google Gemini**), and loads them into a **PostgreSQL + pgvector** vector database.

---

## 1. Project Overview

This ETL pipeline will:
- Load documents from a folder (PDF, TXT, MD, DOCX, etc.)
- Split documents into meaningful chunks
- Generate high-quality embeddings using **Google Gemini** (`text-embedding-004`)
- Store chunks + embeddings + metadata in pgvector
- Provide REST and scheduled triggers
- Include observability and error handling

**Core Technologies**:
- Quarkus 3.x
- LangChain4j
- Google Gemini Embedding Model
- PostgreSQL + pgvector
- RESTEasy Reactive + Scheduler

---

## 2. Required Quarkus Extensions

Make sure the following extensions are added to your project:

```bash
quarkus extension add quarkus-langchain4j-ai-gemini
quarkus extension add quarkus-langchain4j-pgvector
quarkus extension add quarkus-rest-jackson
quarkus extension add quarkus-scheduler
quarkus extension add quarkus-smallrye-health
quarkus extension add quarkus-micrometer
quarkus extension add quarkus-config-yaml   # optional but recommended
```

---

## 3. Configuration

```
# ========================================
# PostgreSQL + pgvector Configuration
# ========================================
quarkus.datasource.db-kind=postgresql
quarkus.datasource.username=${DB_USERNAME:postgres}
quarkus.datasource.password=${DB_PASSWORD:postgres}
quarkus.datasource.jdbc.url=${DB_URL:jdbc:postgresql://localhost:5432/etl_vector_db}

# Vector Store Settings
quarkus.langchain4j.pgvector.dimension=768
quarkus.langchain4j.pgvector.table=embeddings
quarkus.langchain4j.pgvector.drop-table-first=false
quarkus.langchain4j.pgvector.index-type=hnsw

# ========================================
# Google Gemini Embedding Model
# ========================================
quarkus.langchain4j.ai.gemini.api-key=${GEMINI_API_KEY:your-gemini-api-key-here}
quarkus.langchain4j.ai.gemini.embedding-model.model-id=text-embedding-004
quarkus.langchain4j.ai.gemini.embedding-model.output-dimension=768
quarkus.langchain4j.ai.gemini.embedding-model.task-type=RETRIEVAL_DOCUMENT

# Gemini request settings
quarkus.langchain4j.ai.gemini.embedding-model.timeout=90s
quarkus.langchain4j.ai.gemini.embedding-model.log-requests=true
quarkus.langchain4j.ai.gemini.embedding-model.log-responses=false

# ========================================
# Logging & Observability
# ========================================
quarkus.log.level=INFO
quarkus.log.category."dev.langchain4j".level=INFO
quarkus.log.category."com.mycompany.etl".level=DEBUG

# ========================================
# Application Settings
# ========================================
quarkus.http.port=8080
```

--- 

## 4. Package Structure

```
src/main/java/com/mycompany/etl/
├── config/
├── ingestion/
│   ├── IngestionService.java
│   ├── IngestorProducer.java
│   └── IngestionResult.java
├── document/
│   ├── loader/
│   │   ├── DocumentLoader.java
│   │   └── FileSystemDocumentLoader.java
│   └── model/
│       └── DocumentMetadata.java
├── splitter/
│   └── ChunkingConfig.java
├── vector/
│   └── VectorStoreService.java
├── rest/
│   └── IngestionResource.java
├── scheduler/
│   └── IngestionScheduler.java
├── exception/
│   └── IngestionException.java
└── util/
    └── IngestionUtils.java
```

5. Core Implementation

5.1 IngestorProducer.java

```
Javapackage com.mycompany.etl.ingestion;

import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.service.EmbeddingStoreIngestor;
import io.quarkus.langchain4j.pgvector.PgVectorEmbeddingStore;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

@ApplicationScoped
public class IngestorProducer {

    @Produces
    @ApplicationScoped
    public EmbeddingStoreIngestor embeddingStoreIngestor(
            PgVectorEmbeddingStore embeddingStore,
            EmbeddingModel embeddingModel) {

        return EmbeddingStoreIngestor.builder()
                .documentSplitter(DocumentSplitters.recursive(600, 120))
                .embeddingModel(embeddingModel)
                .embeddingStore(embeddingStore)
                .build();
    }
}
```
5.2 IngestionService.java

```
Javapackage com.mycompany.etl.ingestion;

import com.mycompany.etl.document.loader.DocumentLoader;
import dev.langchain4j.data.document.Document;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.nio.file.Path;
import java.util.List;

@ApplicationScoped
public class IngestionService {

    @Inject
    EmbeddingStoreIngestor ingestor;

    @Inject
    DocumentLoader documentLoader;

    public IngestionResult ingestDirectory(Path directoryPath) {
        long startTime = System.currentTimeMillis();

        List<Document> documents = documentLoader.loadDocuments(directoryPath);

        if (documents.isEmpty()) {
            return new IngestionResult(0, 0, "No documents found");
        }

        ingestor.ingest(documents);   // Core ETL: chunk → Gemini embedding → pgvector store

        long durationMs = System.currentTimeMillis() - startTime;

        return new IngestionResult(documents.size(), durationMs, "Success");
    }
}
```
5.3 IngestionResult.java
```
Javapackage com.mycompany.etl.ingestion;

public record IngestionResult(
        int documentsProcessed,
        long durationMs,
        String status
) {}
```
5.4 REST Trigger – IngestionResource.java
```
Javapackage com.mycompany.etl.rest;

import com.mycompany.etl.ingestion.IngestionResult;
import com.mycompany.etl.ingestion.IngestionService;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.nio.file.Paths;

@Path("/ingest")
@Produces(MediaType.APPLICATION_JSON)
public class IngestionResource {

    @Inject
    IngestionService ingestionService;

    @POST
    public Response triggerIngestion(@QueryParam("path") String folderPath) {
        if (folderPath == null || folderPath.isBlank()) {
            return Response.status(400).entity("Missing 'path' parameter").build();
        }

        IngestionResult result = ingestionService.ingestDirectory(Paths.get(folderPath));
        return Response.ok(result).build();
    }
}
5.5 Scheduler (Optional) – IngestionScheduler.java
Javapackage com.mycompany.etl.scheduler;

import com.mycompany.etl.ingestion.IngestionService;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.nio.file.Paths;

@ApplicationScoped
public class IngestionScheduler {

    @Inject
    IngestionService ingestionService;

    // Example: Run every day at 2 AM
    @Scheduled(cron = "0 0 2 * * ?")
    public void scheduledIngestion() {
        String defaultPath = "/app/data/documents";   // configure via properties
        ingestionService.ingestDirectory(Paths.get(defaultPath));
    }
}
```

6. Document Loader (Basic Implementation)

Create DocumentLoader.java (interface) and FileSystemDocumentLoader.java (implementation).
You can start with LangChain4j’s built-in loaders and enhance later with quarkus-docling for better PDF support.


