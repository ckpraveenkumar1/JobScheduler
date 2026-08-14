package org.job.scheduler.database.entities;

import java.time.Instant;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Index;
import javax.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.job.scheduler.database.models.RunStatus;

/**
 * A single execution of a {@link Job}. Records status, timing and (on failure)
 * an error message, forming the queryable run history.
 */
@Entity
@Table(name = "job_runs", indexes = {
        @Index(name = "idx_job_runs_job_started", columnList = "jobId, startedAt"),
        @Index(name = "idx_job_runs_started", columnList = "startedAt")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JobRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long jobId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private RunStatus status;

    @Column(nullable = false)
    private Instant startedAt;

    private Instant finishedAt;

    private Long durationMillis;

    @Column(length = 2000)
    private String errorMessage;
}