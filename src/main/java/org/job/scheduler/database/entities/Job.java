package org.job.scheduler.database.entities;

import java.time.Instant;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Index;
import javax.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * A scheduled job. Its cron expression drives {@link #nextRunTime}, which the
 * scheduler polls to decide when the job should fire. The demo work is a simple
 * sleep of {@link #sleepMillis}; {@link #shouldFail} forces a failure so failed
 * runs can be exercised and recorded.
 */
@Entity
@Table(name = "jobs", indexes = {
        @Index(name = "idx_jobs_next_run_time", columnList = "nextRunTime")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Job {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String cronExpression;

    @Column(nullable = false)
    private long sleepMillis;

    @Column(nullable = false)
    private boolean shouldFail;

    /** Next instant at which this job is due to run. */
    @Column(nullable = false)
    private Instant nextRunTime;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;
}