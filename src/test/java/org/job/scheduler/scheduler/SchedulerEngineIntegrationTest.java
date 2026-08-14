package org.job.scheduler.scheduler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.job.scheduler.database.entities.RunStatus;
import org.job.scheduler.database.repo.JobRepository;
import org.job.scheduler.database.repo.JobRunRepository;
import org.job.scheduler.database.entities.Job;
import org.job.scheduler.database.entities.JobRun;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class SchedulerEngineIntegrationTest {

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private JobRunRepository jobRunRepository;

    private Job saveDueJob(boolean shouldFail) {
        Instant now = Instant.now();
        Job job = new Job();
        job.setName("integration-job");
        job.setCronExpression("* * * * * *");
        job.setSleepMillis(0);
        job.setShouldFail(shouldFail);
        // Due immediately; far-future cron would never fire in test window otherwise.
        job.setNextRunTime(now.minusSeconds(1));
        job.setCreatedAt(now);
        job.setUpdatedAt(now);
        return jobRepository.save(job);
    }

    @Test
    void dueJobFiresAndRecordsSuccessRun() {
        Job job = saveDueJob(false);

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            List<JobRun> runs = jobRunRepository.findByJobIdOrderByStartedAtDesc(job.getId());
            assertThat(runs).isNotEmpty();
            assertThat(runs.get(0).getStatus()).isEqualTo(RunStatus.SUCCESS);
        });

        JobRun run = jobRunRepository.findByJobIdOrderByStartedAtDesc(job.getId()).get(0);
        assertThat(run.getDurationMillis()).isNotNull().isGreaterThanOrEqualTo(0L);
        assertThat(run.getFinishedAt()).isAfterOrEqualTo(run.getStartedAt());

        // Next run time must have advanced past its original (due) value.
        Job reloaded = jobRepository.findById(job.getId()).orElseThrow();
        assertThat(reloaded.getNextRunTime()).isAfter(job.getNextRunTime());
    }

    @Test
    void failingJobRecordsFailedRun() {
        Job job = saveDueJob(true);

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            List<JobRun> runs = jobRunRepository.findByJobIdOrderByStartedAtDesc(job.getId());
            assertThat(runs).isNotEmpty();
            assertThat(runs.get(0).getStatus()).isEqualTo(RunStatus.FAILED);
        });

        JobRun run = jobRunRepository.findByJobIdOrderByStartedAtDesc(job.getId()).get(0);
        assertThat(run.getErrorMessage()).isNotBlank();
    }
}