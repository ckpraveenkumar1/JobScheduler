package org.job.scheduler.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import lombok.Getter;
import org.job.scheduler.database.entities.Job;

/**
 * Outgoing representation of a job.
 */
@Getter
@Schema(description = "Representation of a scheduled job returned by the API")
public class JobResponse {

    @Schema(description = "Auto-generated unique identifier", example = "1")
    private final Long id;

    @Schema(description = "Human-readable name for the job", example = "nightly-report")
    private final String name;

    @Schema(description = "Cron expression controlling when the job fires", example = "0 0 2 * * *")
    private final String cronExpression;

    @Schema(description = "Artificial delay injected into the job body, in milliseconds", example = "500")
    private final long sleepMillis;

    @Schema(description = "When true the job body deliberately throws an exception", example = "false")
    private final boolean shouldFail;

    @Schema(description = "ISO-8601 timestamp of the next scheduled execution", example = "2024-01-16T02:00:00Z")
    private final Instant nextRunTime;

    @Schema(description = "ISO-8601 timestamp when this job was first created", example = "2024-01-15T10:00:00Z")
    private final Instant createdAt;

    @Schema(description = "ISO-8601 timestamp of the last update to this job", example = "2024-01-15T10:00:00Z")
    private final Instant updatedAt;

    public JobResponse(Job job) {
        this.id = job.getId();
        this.name = job.getName();
        this.cronExpression = job.getCronExpression();
        this.sleepMillis = job.getSleepMillis();
        this.shouldFail = job.isShouldFail();
        this.nextRunTime = job.getNextRunTime();
        this.createdAt = job.getCreatedAt();
        this.updatedAt = job.getUpdatedAt();
    }
}