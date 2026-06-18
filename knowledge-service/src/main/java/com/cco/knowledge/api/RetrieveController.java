package com.cco.knowledge.api;

import com.cco.knowledge.api.dto.RetrieveRequest;
import com.cco.knowledge.api.dto.RetrievedChunk;
import com.cco.knowledge.domain.service.RetrievalService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class RetrieveController {

    private final RetrievalService retrievalService;

    public RetrieveController(RetrievalService retrievalService) {
        this.retrievalService = retrievalService;
    }

    @PostMapping("/retrieve")
    public List<RetrievedChunk> retrieve(@Valid @RequestBody RetrieveRequest request) {
        return retrievalService.retrieve(request.query(), request.topK()).stream()
                .map(RetrievedChunk::from)
                .toList();
    }
}
