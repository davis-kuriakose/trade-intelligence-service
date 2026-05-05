package com.tradeintelligence.infrastructure.web.dto;

import java.time.Instant;

public record ErrorResponse(String error, Instant timestamp) {

    public ErrorResponse(String error) {
        this(error, Instant.now());
    }
}
