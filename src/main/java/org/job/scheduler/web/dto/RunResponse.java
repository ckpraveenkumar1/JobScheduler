package org.job.scheduler.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import lombok.Getter;
import org.job.scheduler.database.entities.JobRun;
import org.job.scheduler.database.entities.RunStatus;

/**
 * Outgoing representation of a single job run.
 */
@Getter
@Schema(description = "Representation of a single execution (run) of a scheduled job")
public class RunResponse {

    @Schema(description = "Auto-generated unique identifier for this run", example = "101")
    private final Long id;

    @Schema(description = "ID of the job that produced this run", example = "1")
    private final Long jobId;

    @Schema(description = "Execution status of this run", example = "SUCCESS", allowableValues = {"RUNNING", "SUCCESS", "FAILED"})
    private final RunStatus status;

    @Schema(description = "ISO-8601 timestamp when this run started", example = "2024-01-16T02:00:00Z")
    private final Instant startedAt;

    @Schema(description = "ISO-8601 timestamp when this run finished (null if still RUNNING)", example = "2024-01-16T02:00:01Z")
    private final Instant finishedAt;

    @Schema(description = "Wall-clock duration of the run in milliseconds (null if still RUNNING)", example = "1023")
    private final Long durationMillis;

    @Schema(description = "Exception message if the run FAILED, null otherwise", example = "Simulated failure")
    private final String errorMessage;

    public RunResponse(JobRun run) {
        this.id = run.getId();
        this.jobId = run.getJobId();
        this.status = run.getStatus();
        this.startedAt = run.getStartedAt();
        this.finishedAt = run.getFinishedAt();
        this.durationMillis = run.getDurationMillis();
        this.errorMessage = run.getErrorMessage();
    }
}