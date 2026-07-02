package com.ai.rag.api;

import com.ai.rag.api.dto.IngestionLoadRequest;
import com.ai.rag.api.dto.IngestionLoadResponse;
import com.ai.rag.refactor.ingestion.IngestionPipeline;
import com.ai.rag.refactor.ingestion.IngestionResult;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ingestion")
public class IngestionController {

    private final IngestionPipeline ingestionPipeline;

    public IngestionController(IngestionPipeline ingestionPipeline) {
        this.ingestionPipeline = ingestionPipeline;
    }

    @PostMapping("/load")
    public IngestionLoadResponse load(@RequestBody IngestionLoadRequest request) throws Exception {

        if (request.documentId() == null || request.documentId().isBlank()) {
            throw new IllegalArgumentException("documentId must not be blank");
        }

        if (request.path() == null || request.path().isBlank()) {
            throw new IllegalArgumentException("path must not be blank");
        }

        IngestionResult result = ingestionPipeline.ingest(
                request.documentId(),
                request.path()
        );

        return IngestionLoadResponse.from(result);
    }
}