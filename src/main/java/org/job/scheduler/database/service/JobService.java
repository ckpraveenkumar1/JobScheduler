package org.job.scheduler.database.service;

import java.time.Instant;
import java.util.List;
import org.job.scheduler.database.models.JobSpec;
import org.job.scheduler.database.repo.JobRepository;
import org.job.scheduler.exception.JobNotFoundException;
import org.job.scheduler.scheduler.NextRunCalculator;
import org.job.scheduler.database.entities.Job;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * CRUD operations for jobs. On create and update it validates the cron
 * expression and (re)computes the initial {@code nextRunTime} so the scheduler
 * can pick the job up.
 */
@Service
public class JobService {

    private final JobRepository jobRepository;
    private final NextRunCalculator nextRunCalculator;

    public JobService(JobRepository jobRepository, NextRunCalculator nextRunCalculator) {
        this.jobRepository = jobRepository;
        this.nextRunCalculator = nextRunCalculator;
    }

    @Transactional
    public Job create(JobSpec spec) {
        Instant now = Instant.now();
        Job job = new Job();
        applySpec(job, spec, now);
        job.setCreatedAt(now);
        job.setUpdatedAt(now);
        return jobRepository.save(job);
    }

    @Transactional(readOnly = true)
    public List<Job> findAll() {
        return jobRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Job findById(Long id) {
        return jobRepository.findById(id).orElseThrow(() -> new JobNotFoundException(id));
    }

    @Transactional
    public Job update(Long id, JobSpec spec) {
        Job job = findById(id);
        applySpec(job, spec, Instant.now());
        job.setUpdatedAt(Instant.now());
        return jobRepository.save(job);
    }

    @Transactional
    public void delete(Long id) {
        if (!jobRepository.existsById(id)) {
            throw new JobNotFoundException(id);
        }
        jobRepository.deleteById(id);
    }

    /**
     * Validates the cron expression, copies fields onto the job and recomputes
     * the next run time relative to {@code reference}.
     */
    private void applySpec(Job job, JobSpec spec, Instant reference) {
        nextRunCalculator.validate(spec.getCronExpression());
        job.setName(spec.getName());
        job.setCronExpression(spec.getCronExpression());
        job.setSleepMillis(spec.getSleepMillis());
        job.setShouldFail(spec.isShouldFail());
        job.setNextRunTime(nextRunCalculator.nextRunAfter(spec.getCronExpression(), reference));
    }
}