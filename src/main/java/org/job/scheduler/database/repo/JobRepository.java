package org.job.scheduler.database.repo;

import java.time.Instant;
import java.util.List;
import org.job.scheduler.database.entities.Job;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence for {@link Job}. The scheduler uses
 * {@link #findByNextRunTimeLessThanEqual(Instant)} to find due jobs each tick.
 */
public interface JobRepository extends JpaRepository<Job, Long> {

    List<Job> findByNextRunTimeLessThanEqual(Instant now);
}