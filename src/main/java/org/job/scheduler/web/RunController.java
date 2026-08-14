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
import org.job.scheduler.database.service.RunService;
import org.job.scheduler.web.dto.RunResponse;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint for listing recent runs across all jobs, newest-first.
 */
@RestController
@Tag(name = "Runs", description = "Inspect recent job executions across all jobs")
public class RunController {

    private final RunService runService;

    public RunController(RunService runService) {
        this.runService = runService;
    }

    @Operation(
        summary = "List recent runs",
        description = "Returns the most recent job executions across all jobs, ordered from newest to oldest. "
                + "Use the optional `limit` parameter to cap the number of results.")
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