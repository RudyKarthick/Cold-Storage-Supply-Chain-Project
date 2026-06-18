package com.cco.knowledge.api;

import com.cco.knowledge.api.dto.CopilotAnswer;
import com.cco.knowledge.api.dto.RetrieveRequest;
import com.cco.knowledge.api.dto.RetrievedChunk;
import com.cco.knowledge.domain.service.CopilotService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CopilotController {

    private final CopilotService copilotService;

    public CopilotController(CopilotService copilotService) {
        this.copilotService = copilotService;
    }

    @PostMapping("/ask")
    public CopilotAnswer ask(@Valid @RequestBody RetrieveRequest request) {
        var result = copilotService.ask(request.query(), request.topK());
        return new CopilotAnswer(
                result.answer(),
                result.chunks().stream().map(RetrievedChunk::from).toList()
        );
    }
}
