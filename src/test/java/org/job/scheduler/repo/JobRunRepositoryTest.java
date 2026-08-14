package org.job.scheduler.repo;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.job.scheduler.database.entities.RunStatus;
import org.job.scheduler.database.repo.JobRepository;
import org.job.scheduler.database.repo.JobRunRepository;
import org.job.scheduler.database.entities.Job;
import org.job.scheduler.database.entities.JobRun;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
class JobRunRepositoryTest {

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private JobRunRepository jobRunRepository;

    private Job newJob() {
        Instant now = Instant.now();
        Job job = new Job();
        job.setName("test-job");
        job.setCronExpression("0 * * * * *");
        job.setSleepMillis(0);
        job.setShouldFail(false);
        job.setNextRunTime(now.plusSeconds(60));
        job.setCreatedAt(now);
        job.setUpdatedAt(now);
        return job;
    }

    private JobRun run(Long jobId, Instant startedAt, RunStatus status) {
        JobRun r = new JobRun();
        r.setJobId(jobId);
        r.setStatus(status);
        r.setStartedAt(startedAt);
        r.setFinishedAt(startedAt.plusMillis(5));
        r.setDurationMillis(5L);
        return r;
    }

    @Test
    void findByJobId_returnsRunsNewestFirst() {
        Job job = jobRepository.save(newJob());
        Instant base = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        jobRunRepository.save(run(job.getId(), base.minusSeconds(10), RunStatus.SUCCESS));
        jobRunRepository.save(run(job.getId(), base.minusSeconds(5), RunStatus.FAILED));
        jobRunRepository.save(run(job.getId(), base, RunStatus.SUCCESS));

        List<JobRun> runs = jobRunRepository.findByJobIdOrderByStartedAtDesc(job.getId());

        assertThat(runs).hasSize(3);
        assertThat(runs.get(0).getStartedAt()).isAfterOrEqualTo(runs.get(1).getStartedAt());
        assertThat(runs.get(1).getStartedAt()).isAfterOrEqualTo(runs.get(2).getStartedAt());
        assertThat(runs.get(0).getStartedAt()).isEqualTo(base);
    }

    @Test
    void findAllRecent_respectsLimitAndOrder() {
        Job job = jobRepository.save(newJob());
        Instant base = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        for (int i = 0; i < 5; i++) {
            jobRunRepository.save(run(job.getId(), base.minusSeconds(i), RunStatus.SUCCESS));
        }

        List<JobRun> recent = jobRunRepository.findAllByOrderByStartedAtDesc(PageRequest.of(0, 3));

        assertThat(recent).hasSize(3);
        assertThat(recent.get(0).getStartedAt()).isEqualTo(base);
        assertThat(recent.get(0).getStartedAt()).isAfter(recent.get(2).getStartedAt());
    }
}