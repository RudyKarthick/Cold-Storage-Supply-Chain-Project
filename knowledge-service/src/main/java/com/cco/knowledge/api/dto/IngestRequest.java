package com.cco.knowledge.api.dto;

import com.cco.knowledge.domain.model.DocumentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record IngestRequest(
        @NotBlank String sourceId,
        @NotNull DocumentType type,
        @NotBlank String text
) {
}
