package com.tradeintelligence.infrastructure.web.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "Error response body")
public record ErrorResponse(
        @Schema(description = "Human-readable error detail") String error,
        @JsonFormat(shape = JsonFormat.Shape.STRING)
        @Schema(description = "UTC timestamp of the error") Instant timestamp
) {
    public ErrorResponse(String error) {
        this(error, Instant.now());
    }
}
