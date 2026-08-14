package org.job.scheduler.database.models;

/**
 * Lifecycle status of a single job execution.
 */
public enum RunStatus {
    RUNNING,
    SUCCESS,
    FAILED
}