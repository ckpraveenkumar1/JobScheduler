package org.job.scheduler.scheduler;

import java.time.Duration;
import java.time.Instant;
import org.job.scheduler.database.entities.Job;
import org.job.scheduler.database.entities.RunStatus;
import org.job.scheduler.database.repo.JobRunRepository;
import org.job.scheduler.database.entities.JobRun;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Executes a single job and records its run history.
 *
 * <p>The flow is: persist a {@link JobRun} in {@link RunStatus#RUNNING} state,
 * invoke the {@link DemoTask}, then update the run with the terminal status,
 * finish time and duration. Any exception is captured as a failure with its
 * message, so both successful and failed runs are recorded.
 */
@Component
public class JobExecutor {

    private static final Logger log = LoggerFactory.getLogger(JobExecutor.class);
    private static final int MAX_ERROR_LENGTH = 2000;

    private final JobRunRepository jobRunRepository;

    public JobExecutor(JobRunRepository jobRunRepository, DemoTask demoTask) {
        this.jobRunRepository = jobRunRepository;
        this.demoTask = demoTask;
    }

    private final DemoTask demoTask;

    /**
     * Runs the job and records exactly one {@link JobRun}.
     *
     * @return the persisted run record (SUCCESS or FAILED)
     */
    public JobRun execute(Job job) {
        Instant startedAt = Instant.now();
        JobRun run = new JobRun();
        run.setJobId(job.getId());
        run.setStatus(RunStatus.RUNNING);
        run.setStartedAt(startedAt);
        run = jobRunRepository.save(run);

        try {
            demoTask.run(job);
            complete(run, RunStatus.SUCCESS, startedAt, null);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            complete(run, RunStatus.FAILED, startedAt, "Interrupted: " + ex.getMessage());
        } catch (Exception ex) {
            log.debug("Job {} failed", job.getId(), ex);
            complete(run, RunStatus.FAILED, startedAt, ex.getMessage());
        }
        return jobRunRepository.save(run);
    }

    private void complete(JobRun run, RunStatus status, Instant startedAt, String error) {
        Instant finishedAt = Instant.now();
        run.setStatus(status);
        run.setFinishedAt(finishedAt);
        run.setDurationMillis(Duration.between(startedAt, finishedAt).toMillis());
        if (error != null) {
            run.setErrorMessage(error.length() > MAX_ERROR_LENGTH
                    ? error.substring(0, MAX_ERROR_LENGTH) : error);
        }
    }
}