package org.job.scheduler.exception;

/** Thrown when a job lookup by id finds nothing. */
public class JobNotFoundException extends RuntimeException {
    public JobNotFoundException(Long id) {
        super("Job not found: " + id);
    }
}