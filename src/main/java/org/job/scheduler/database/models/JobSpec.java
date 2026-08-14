package org.job.scheduler.database.models;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Fields required to create or update a job. Used by the service layer to keep
 * the web DTOs out of the domain logic.
 */
@Getter
@RequiredArgsConstructor
public class JobSpec {

    private final String name;
    private final String cronExpression;
    private final long sleepMillis;
    private final boolean shouldFail;
}