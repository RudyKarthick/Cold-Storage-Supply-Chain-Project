package com.cco.notification.api.dto;

import jakarta.validation.constraints.NotBlank;

public record SnoozeRequest(@NotBlank String reason) {
}
