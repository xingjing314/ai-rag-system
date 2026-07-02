package com.ai.rag.api;

import com.ai.rag.api.dto.RagAskRequest;
import com.ai.rag.api.dto.RagAskResponse;
import com.ai.rag.refactor.facade.RagFacade;
import com.ai.rag.refactor.model.RagResponse;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/rag")
public class RagController {

    private final RagFacade ragFacade;

    public RagController(RagFacade ragFacade) {
        this.ragFacade = ragFacade;
    }

    @PostMapping("/ask")
    public RagAskResponse ask(@RequestBody RagAskRequest request) {

        if (request.question() == null || request.question().isBlank()) {
            throw new IllegalArgumentException("question must not be blank");
        }

        RagResponse response = ragFacade.ask(request.question());

        return RagAskResponse.from(response);
    }
}