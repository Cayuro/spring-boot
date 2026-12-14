package com.epam.gymcrm.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "Error body returned by every 4xx/5xx response")
public record ErrorResponse(
        @Schema(description = "Moment the error happened (UTC)", example = "2025-06-30T10:15:30Z")
        Instant timestamp,
        @Schema(description = "HTTP status code", example = "401")
        int status,
        @Schema(description = "HTTP reason phrase", example = "Unauthorized")
        String error,
        @Schema(description = "Human-readable explanation", example = "Invalid username or password")
        String message,
        @Schema(description = "Value of X-Transaction-Id, to correlate with the logs",
                example = "3f2b8c1e-9a47-4d52-8e0b-7c1f4a9d2b6e")
        String transactionId
) {
}
