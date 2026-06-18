package com.cco.ontology.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * POST body for graph queries where an Instant cannot be embedded in the URL path.
 *
 * <p>TODO FR-ONT-01: validate containerId resolves to a known container
 */
public record AsOfQuery(
        @NotBlank String containerId,
        @NotNull Instant asOf
) {}
