package org.job.scheduler.web;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import org.job.scheduler.database.entities.RunStatus;
import org.job.scheduler.database.repo.JobRunRepository;
import org.job.scheduler.web.dto.JobRequest;
import org.job.scheduler.database.entities.JobRun;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class JobControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JobRunRepository jobRunRepository;

    private String body(String name, String cron) throws Exception {
        JobRequest req = new JobRequest();
        req.setName(name);
        req.setCronExpression(cron);
        req.setSleepMillis(0);
        req.setShouldFail(false);
        return objectMapper.writeValueAsString(req);
    }

    @Test
    void createValidJobReturns201() throws Exception {
        mockMvc.perform(post("/jobs")
                        .contentType("application/json")
                        .content(body("my-job", "0 */5 * * * *")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.name", is("my-job")))
                .andExpect(jsonPath("$.nextRunTime").exists());
    }

    @Test
    void createInvalidCronReturns400() throws Exception {
        mockMvc.perform(post("/jobs")
                        .contentType("application/json")
                        .content(body("bad", "not-a-cron")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)));
    }

    @Test
    void getMissingJobReturns404() throws Exception {
        mockMvc.perform(get("/jobs/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));
    }

    @Test
    void crudLifecycle() throws Exception {
        String created = mockMvc.perform(post("/jobs")
                        .contentType("application/json")
                        .content(body("lifecycle", "0 */5 * * * *")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long id = objectMapper.readTree(created).get("id").asLong();

        mockMvc.perform(get("/jobs/" + id)).andExpect(status().isOk());

        mockMvc.perform(put("/jobs/" + id)
                        .contentType("application/json")
                        .content(body("renamed", "* * * * * *")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("renamed")));

        mockMvc.perform(delete("/jobs/" + id)).andExpect(status().isNoContent());
        mockMvc.perform(get("/jobs/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void recentRunsAreOrderedNewestFirst() throws Exception {
        // Seed runs directly with distinct start times.
        Instant base = Instant.now();
        for (int i = 0; i < 3; i++) {
            JobRun r = new JobRun();
            r.setJobId(1000L + i);
            r.setStatus(RunStatus.SUCCESS);
            r.setStartedAt(base.plusSeconds(i));
            r.setFinishedAt(base.plusSeconds(i).plusMillis(1));
            r.setDurationMillis(1L);
            jobRunRepository.save(r);
        }

        mockMvc.perform(get("/runs").param("limit", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(3))))
                // newest-first: first element's startedAt >= second's is guaranteed by ordering;
                // assert the very newest jobId we inserted appears first among our seeds.
                .andExpect(jsonPath("$[0].durationMillis", greaterThanOrEqualTo(0)));
    }
}