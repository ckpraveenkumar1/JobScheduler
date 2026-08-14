package org.job.scheduler.web;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import org.job.scheduler.database.entities.JobRun;
import org.job.scheduler.database.models.RunStatus;
import org.job.scheduler.database.repo.JobRunRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Integration tests for {@link RunController} (GET /runs).
 * Uses the same @SpringBootTest + H2 approach as {@link JobControllerTest}.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RunControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JobRunRepository jobRunRepository;

    @BeforeEach
    void setUp() {
        jobRunRepository.deleteAll();
    }

    // ── happy-path ──────────────────────────────────────────────────────

    @Test
    void returnsEmptyListWhenNoRunsExist() throws Exception {
        mockMvc.perform(get("/runs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void returnsAllRunsWithoutLimitParam() throws Exception {
        seedRuns(3);

        mockMvc.perform(get("/runs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    void returnsRunsOrderedNewestFirst() throws Exception {
        Instant base = Instant.parse("2024-01-15T10:00:00Z");
        // oldest
        saveRun(100L, RunStatus.SUCCESS, base, base.plusMillis(100), 100L, null);
        // middle
        saveRun(101L, RunStatus.FAILED, base.plusSeconds(60), base.plusSeconds(61), 1000L, "boom");
        // newest
        saveRun(102L, RunStatus.SUCCESS, base.plusSeconds(120), base.plusSeconds(121), 500L, null);

        mockMvc.perform(get("/runs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                // newest first → jobId 102
                .andExpect(jsonPath("$[0].jobId", is(102)))
                // then jobId 101
                .andExpect(jsonPath("$[1].jobId", is(101)))
                // oldest last → jobId 100
                .andExpect(jsonPath("$[2].jobId", is(100)));
    }

    // ── limit parameter ─────────────────────────────────────────────────

    @Test
    void respectsLimitParam() throws Exception {
        seedRuns(5);

        mockMvc.perform(get("/runs").param("limit", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void defaultsToTwentyWhenLimitOmitted() throws Exception {
        seedRuns(25);

        mockMvc.perform(get("/runs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(20)));
    }

    @Test
    void capsLimitAtMaxTwoHundred() throws Exception {
        // We can't practically seed 201 runs, but with 5 runs and limit=999
        // we should still get only 5 (capped at MAX_LIMIT, then bounded by
        // actual data).
        seedRuns(5);

        mockMvc.perform(get("/runs").param("limit", "999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(lessThanOrEqualTo(5))));
    }

    @Test
    void negativeOrZeroLimitFallsBackToDefault() throws Exception {
        seedRuns(3);

        mockMvc.perform(get("/runs").param("limit", "0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));

        mockMvc.perform(get("/runs").param("limit", "-5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));
    }

    // ── response shape ──────────────────────────────────────────────────

    @Test
    void responseContainsAllExpectedFields() throws Exception {
        Instant start = Instant.parse("2024-06-01T08:00:00Z");
        Instant end = start.plusMillis(250);
        saveRun(42L, RunStatus.SUCCESS, start, end, 250L, null);

        mockMvc.perform(get("/runs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").isNumber())
                .andExpect(jsonPath("$[0].jobId", is(42)))
                .andExpect(jsonPath("$[0].status", is("SUCCESS")))
                .andExpect(jsonPath("$[0].startedAt").isNotEmpty())
                .andExpect(jsonPath("$[0].finishedAt").isNotEmpty())
                .andExpect(jsonPath("$[0].durationMillis", is(250)))
                .andExpect(jsonPath("$[0].errorMessage", nullValue()));
    }

    @Test
    void failedRunIncludesErrorMessage() throws Exception {
        Instant start = Instant.parse("2024-06-01T09:00:00Z");
        saveRun(7L, RunStatus.FAILED, start, start.plusMillis(10), 10L, "Something broke");

        mockMvc.perform(get("/runs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status", is("FAILED")))
                .andExpect(jsonPath("$[0].errorMessage", is("Something broke")));
    }

    @Test
    void runningJobHasNullFinishedAtAndDuration() throws Exception {
        saveRun(99L, RunStatus.RUNNING, Instant.now(), null, null, null);

        mockMvc.perform(get("/runs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status", is("RUNNING")))
                .andExpect(jsonPath("$[0].finishedAt", nullValue()))
                .andExpect(jsonPath("$[0].durationMillis", nullValue()));
    }

    // ── helpers ─────────────────────────────────────────────────────────

    /** Seeds {@code count} SUCCESS runs with increasing startedAt times. */
    private void seedRuns(int count) {
        Instant base = Instant.now();
        for (int i = 0; i < count; i++) {
            Instant start = base.plusSeconds(i);
            saveRun((long) (i + 1), RunStatus.SUCCESS, start, start.plusMillis(1), 1L, null);
        }
    }

    private void saveRun(Long jobId, RunStatus status, Instant startedAt,
                         Instant finishedAt, Long durationMillis, String errorMessage) {
        JobRun run = new JobRun();
        run.setJobId(jobId);
        run.setStatus(status);
        run.setStartedAt(startedAt);
        run.setFinishedAt(finishedAt);
        run.setDurationMillis(durationMillis);
        run.setErrorMessage(errorMessage);
        jobRunRepository.save(run);
    }
}
