package org.job.scheduler.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.job.scheduler.database.repo.JobRepository;
import org.job.scheduler.exception.JobNotFoundException;
import org.job.scheduler.database.service.JobService;
import org.job.scheduler.database.models.JobSpec;
import org.job.scheduler.scheduler.NextRunCalculator;
import org.job.scheduler.database.entities.Job;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
@Import({JobService.class, NextRunCalculator.class})
class JobServiceTest {

    @Autowired
    private JobService jobService;

    @Autowired
    private JobRepository jobRepository;

    private JobSpec spec(String cron) {
        return new JobSpec("job", cron, 0, false);
    }

    @Test
    void createComputesNextRunTime() {
        Job job = jobService.create(spec("0 */5 * * * *"));

        assertThat(job.getId()).isNotNull();
        assertThat(job.getNextRunTime()).isNotNull().isAfter(job.getCreatedAt());
    }

    @Test
    void createRejectsInvalidCron() {
        assertThatThrownBy(() -> jobService.create(spec("nope")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void updateRecomputesNextRunTimeAndFields() {
        Job job = jobService.create(spec("0 */5 * * * *"));

        Job updated = jobService.update(job.getId(),
                new JobSpec("renamed", "* * * * * *", 50, true));

        assertThat(updated.getName()).isEqualTo("renamed");
        assertThat(updated.getSleepMillis()).isEqualTo(50);
        assertThat(updated.isShouldFail()).isTrue();
        assertThat(updated.getCronExpression()).isEqualTo("* * * * * *");
        assertThat(updated.getNextRunTime()).isNotNull();
    }

    @Test
    void deleteRemovesJob() {
        Job job = jobService.create(spec("* * * * * *"));

        jobService.delete(job.getId());

        assertThat(jobRepository.findById(job.getId())).isEmpty();
    }

    @Test
    void findByMissingIdThrows() {
        assertThatThrownBy(() -> jobService.findById(9999L))
                .isInstanceOf(JobNotFoundException.class);
    }
}