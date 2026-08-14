package org.job.scheduler.scheduler;

import org.job.scheduler.database.entities.Job;
import org.springframework.stereotype.Component;

/**
 * The unit of work a job performs when it fires. For this scheduler the work is
 * a simple demo: sleep for the job's configured duration, then optionally throw
 * to simulate a failure. This keeps runs deterministic and lets tests cover both
 * successful and failed executions.
 */
@Component
public class DemoTask {

    /**
     * Executes the demo work for the given job.
     *
     * @throws InterruptedException if the sleep is interrupted
     * @throws JobFailedException if the job is configured to fail
     */
    public void run(Job job) throws InterruptedException {
        long sleep = job.getSleepMillis();
        if (sleep > 0) {
            Thread.sleep(sleep);
        }
        if (job.isShouldFail()) {
            throw new JobFailedException(
                    "Job '" + job.getName() + "' failed as configured (shouldFail=true)");
        }
    }

    /** Raised when a job deliberately fails. */
    public static class JobFailedException extends RuntimeException {
        public JobFailedException(String message) {
            super(message);
        }
    }
}