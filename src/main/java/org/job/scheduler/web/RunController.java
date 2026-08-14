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
import org.job.scheduler.service.RunService;
import org.job.scheduler.web.dto.ErrorResponse;
import org.job.scheduler.web.dto.RunResponse;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint for listing recent runs across all jobs, newest-first plus per-job run history.
 */
@RestController
@Tag(name = "Runs", description = "Inspect recent job executions across all jobs")
public class RunController {

    private final RunService runService;

    public RunController(RunService runService) {
        this.runService = runService;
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

    @Operation(
        summary = "List recent runs",
        description = "Returns the most recent job executions across all jobs, ordered from newest to oldest. "
                + "Use the optional `limit` parameter to cap the number of results. If limit is not provided it will be " +
                "defaulted to 20. Max limit is 200 runs")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Successful retrieval",
                content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                        array = @ArraySchema(schema = @Schema(implementation = RunResponse.class))))
    })
    @GetMapping("/runs")
    public List<RunResponse> recent(
            @Parameter(description = "Maximum number of runs to return. Omit to return all runs.", example = "20")
            @RequestParam(required = false) Integer limit) {
        return runService.recentRuns(limit).stream()
                .map(RunResponse::new)
                .collect(Collectors.toList());
    }
}