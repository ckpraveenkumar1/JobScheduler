package org.job.scheduler.scheduler;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.job.scheduler.database.entities.RunStatus;
import org.job.scheduler.database.repo.JobRepository;
import org.job.scheduler.database.repo.JobRunRepository;
import org.job.scheduler.database.entities.Job;
import org.job.scheduler.database.entities.JobRun;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
@Import({JobExecutor.class, DemoTask.class})
class JobExecutorTest {

    @Autowired
    private JobExecutor jobExecutor;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private JobRunRepository jobRunRepository;

    private Job saveJob(long sleepMillis, boolean shouldFail) {
        Instant now = Instant.now();
        Job job = new Job();
        job.setName("job");
        job.setCronExpression("* * * * * *");
        job.setSleepMillis(sleepMillis);
        job.setShouldFail(shouldFail);
        job.setNextRunTime(now);
        job.setCreatedAt(now);
        job.setUpdatedAt(now);
        return jobRepository.save(job);
    }

    @Test
    void successfulRunIsRecorded() {
        Job job = saveJob(10, false);

        JobRun run = jobExecutor.execute(job);

        assertThat(run.getStatus()).isEqualTo(RunStatus.SUCCESS);
        assertThat(run.getErrorMessage()).isNull();
        assertThat(run.getStartedAt()).isNotNull();
        assertThat(run.getFinishedAt()).isNotNull();
        assertThat(run.getFinishedAt()).isAfterOrEqualTo(run.getStartedAt());
        assertThat(run.getDurationMillis()).isNotNull();
        assertThat(run.getDurationMillis()).isGreaterThanOrEqualTo(0L);
        assertThat(jobRunRepository.findByJobIdOrderByStartedAtDesc(job.getId())).hasSize(1);
    }

    @Test
    void failedRunIsRecordedWithErrorMessage() {
        Job job = saveJob(0, true);

        JobRun run = jobExecutor.execute(job);

        assertThat(run.getStatus()).isEqualTo(RunStatus.FAILED);
        assertThat(run.getErrorMessage()).isNotBlank();
        assertThat(run.getErrorMessage()).contains("shouldFail=true");
        assertThat(run.getFinishedAt()).isAfterOrEqualTo(run.getStartedAt());
        assertThat(run.getDurationMillis()).isNotNull();
        assertThat(jobRunRepository.findByJobIdOrderByStartedAtDesc(job.getId())).hasSize(1);
    }
}