package com.cco.knowledge.api.dto;

import jakarta.validation.constraints.NotBlank;

public record RetrieveRequest(
        @NotBlank String query,
        Integer topK
) {
}
