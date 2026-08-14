package org.job.scheduler.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.stream.Collectors;
import org.job.scheduler.database.entities.Job;
import org.job.scheduler.database.models.JobSpec;
import org.job.scheduler.database.service.JobService;
import org.job.scheduler.database.service.RunService;
import org.job.scheduler.web.dto.ErrorResponse;
import org.job.scheduler.web.dto.JobRequest;
import org.job.scheduler.web.dto.JobResponse;
import org.job.scheduler.web.dto.RunResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * CRUD endpoints for jobs plus per-job run history.
 */
@RestController
@RequestMapping("/jobs")
@Tag(name = "Jobs", description = "Create, read, update, and delete scheduled jobs and inspect their run history")
public class JobController {

    private final JobService jobService;
    private final RunService runService;

    public JobController(JobService jobService, RunService runService) {
        this.jobService = jobService;
        this.runService = runService;
    }

    @Operation(summary = "Create a new job", description = "Registers a new scheduled job. The job will begin firing on the provided cron schedule immediately after creation.")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Job created successfully",
                content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = JobResponse.class))),
        @ApiResponse(responseCode = "400", description = "Invalid request body (e.g. blank name or negative sleepMillis)",
                content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public JobResponse create(@RequestBody JobRequest request) {
        Job job = jobService.create(toSpec(request));
        return new JobResponse(job);
    }

    @Operation(summary = "List all jobs", description = "Returns every registered job, ordered by creation time ascending.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Successful retrieval",
                content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                        array = @ArraySchema(schema = @Schema(implementation = JobResponse.class))))
    })
    @GetMapping
    public List<JobResponse> list() {
        return jobService.findAll().stream()
                .map(JobResponse::new)
                .collect(Collectors.toList());
    }

    @Operation(summary = "Get a job by ID", description = "Returns a single job identified by its numeric ID.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Job found",
                content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = JobResponse.class))),
        @ApiResponse(responseCode = "404", description = "No job exists with the given ID",
                content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/{id}")
    public JobResponse get(
            @Parameter(description = "Numeric ID of the job to retrieve", example = "1", required = true)
            @PathVariable Long id) {
        return new JobResponse(jobService.findById(id));
    }

    @Operation(summary = "Update a job", description = "Replaces the configuration of an existing job. The new cron schedule takes effect immediately.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Job updated successfully",
                content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = JobResponse.class))),
        @ApiResponse(responseCode = "400", description = "Invalid request body",
                content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class))),
        @ApiResponse(responseCode = "404", description = "No job exists with the given ID",
                content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PutMapping("/{id}")
    public JobResponse update(
            @Parameter(description = "Numeric ID of the job to update", example = "1", required = true)
            @PathVariable Long id,
            @RequestBody JobRequest request) {
        return new JobResponse(jobService.update(id, toSpec(request)));
    }

    @Operation(summary = "Delete a job", description = "Permanently removes the job and stops its schedule. Associated run history is preserved.")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Job deleted successfully"),
        @ApiResponse(responseCode = "404", description = "No job exists with the given ID",
                content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @Parameter(description = "Numeric ID of the job to delete", example = "1", required = true)
            @PathVariable Long id) {
        jobService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "List runs for a job", description = "Returns the full execution history for the specified job, ordered from newest to oldest.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Run history retrieved",
                content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                        array = @ArraySchema(schema = @Schema(implementation = RunResponse.class)))),
        @ApiResponse(responseCode = "404", description = "No job exists with the given ID",
                content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/{id}/runs")
    public List<RunResponse> runs(
            @Parameter(description = "Numeric ID of the job whose run history to retrieve", example = "1", required = true)
            @PathVariable Long id) {
        return runService.runsForJob(id).stream()
                .map(RunResponse::new)
                .collect(Collectors.toList());
    }

    private JobSpec toSpec(JobRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Request body is required");
        }
        if (request.getName() == null || request.getName().isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        if (request.getSleepMillis() < 0) {
            throw new IllegalArgumentException("sleepMillis must be >= 0");
        }
        return new JobSpec(
                request.getName().trim(),
                request.getCronExpression(),
                request.getSleepMillis(),
                request.isShouldFail());
    }
}