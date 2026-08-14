package org.job.scheduler.database.repo;

import java.util.List;
import org.job.scheduler.database.entities.JobRun;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence and history queries for {@link JobRun}. Results are ordered
 * newest-first by start time.
 */
public interface JobRunRepository extends JpaRepository<JobRun, Long> {

    List<JobRun> findByJobIdOrderByStartedAtDesc(Long jobId);

    List<JobRun> findAllByOrderByStartedAtDesc(Pageable pageable);
}