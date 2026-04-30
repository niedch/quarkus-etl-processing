package ai.labs.etl.rest;

import ai.labs.etl.ingestion.IngestionResult;
import ai.labs.etl.ingestion.IngestionService;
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
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("Missing 'path' parameter")
                    .build();
        }

        IngestionResult result = ingestionService.ingestDirectory(Paths.get(folderPath));
        return Response.ok(result).build();
    }

    @POST
    @Path("/document")
    public Response ingestSingleDocument(@QueryParam("path") String filePath) {
        if (filePath == null || filePath.isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("Missing 'path' parameter")
                    .build();
        }

        IngestionResult result = ingestionService.ingestDocument(Paths.get(filePath));
        return Response.ok(result).build();
    }
}
