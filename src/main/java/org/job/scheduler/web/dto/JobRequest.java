package org.job.scheduler.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * Incoming payload for creating or updating a job.
 */
@Getter
@Setter
@Schema(description = "Request body for creating or updating a scheduled job")
public class JobRequest {

    @Schema(description = "Human-readable name for the job", example = "nightly-report", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    @Schema(description = "Cron expression controlling when the job fires (standard 6-field Spring cron format)",
            example = "0 0 2 * * *")
    private String cronExpression;

    @Schema(description = "Artificial delay injected into the job body, in milliseconds. Use 0 for no delay.",
            example = "500", defaultValue = "0")
    private long sleepMillis;

    @Schema(description = "When true the job body deliberately throws an exception, producing a FAILED run",
            example = "false", defaultValue = "false")
    private boolean shouldFail;
}