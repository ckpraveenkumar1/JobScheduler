package org.job.scheduler.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Schema representation of the error response body produced by
 * {@link org.job.scheduler.exception.GlobalExceptionHandler}.
 * Used exclusively to drive Swagger UI documentation; the actual
 * {@code Map} returned by the handler is serialised identically.
 */
@Schema(description = "Standard error response body")
public class ErrorResponse {

    @Schema(description = "ISO-8601 timestamp of the error", example = "2024-01-15T10:30:00Z")
    private String timestamp;

    @Schema(description = "HTTP status code", example = "404")
    private int status;

    @Schema(description = "HTTP reason phrase", example = "Not Found")
    private String error;

    @Schema(description = "Human-readable error detail", example = "Job not found: 42")
    private String message;

    public ErrorResponse() {}

    public String getTimestamp() { return timestamp; }
    public int getStatus()       { return status; }
    public String getError()     { return error; }
    public String getMessage()   { return message; }
}
