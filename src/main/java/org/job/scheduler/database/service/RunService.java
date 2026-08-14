package org.job.scheduler.database.service;

import java.util.List;
import org.job.scheduler.database.repo.JobRunRepository;
import org.job.scheduler.database.entities.JobRun;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Read-only queries over run history, always newest-first.
 */
@Service
public class RunService {

    private static final int DEFAULT_LIMIT = 20;
    private static final int MAX_LIMIT = 200;

    private final JobRunRepository jobRunRepository;
    private final JobService jobService;

    public RunService(JobRunRepository jobRunRepository, JobService jobService) {
        this.jobRunRepository = jobRunRepository;
        this.jobService = jobService;
    }

    /** Recent runs across all jobs, newest-first, capped for safety. */
    @Transactional(readOnly = true)
    public List<JobRun> recentRuns(Integer limit) {
        int effective = normalizeLimit(limit);
        return jobRunRepository.findAllByOrderByStartedAtDesc(PageRequest.of(0, effective));
    }

    /** All runs for one job, newest-first. Verifies the job exists first. */
    @Transactional(readOnly = true)
    public List<JobRun> runsForJob(Long jobId) {
        jobService.findById(jobId);
        return jobRunRepository.findByJobIdOrderByStartedAtDesc(jobId);
    }

    private int normalizeLimit(Integer limit) {
        if (limit == null || limit <= 0) {
            return DEFAULT_LIMIT;
        }
        return Math.min(limit, MAX_LIMIT);
    }
}