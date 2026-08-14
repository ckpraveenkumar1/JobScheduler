package org.job.scheduler.scheduler;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import org.job.scheduler.database.repo.JobRepository;
import org.job.scheduler.database.entities.Job;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Central poller that drives job execution.
 *
 * <p>A single scheduler thread wakes every {@code poll-interval-millis} and asks
 * the database for jobs whose {@code nextRunTime} is at or before now. For each
 * due job it:
 * <ol>
 *   <li>computes and persists the next run time immediately, so the job cannot be
 *       picked up again on the next tick while it is still running (no double-fire);</li>
 *   <li>submits the actual execution to a fixed thread pool, so a slow job never
 *       blocks the poller or other jobs.</li>
 * </ol>
 *
 * <p>Firing precision is bounded by the poll interval.
 */
@Component
public class SchedulerEngine {

    private static final Logger log = LoggerFactory.getLogger(SchedulerEngine.class);

    private final JobRepository jobRepository;
    private final JobExecutor jobExecutor;
    private final NextRunCalculator nextRunCalculator;
    private final long pollIntervalMillis;
    private final int poolSize;

    private ScheduledExecutorService poller;
    private ExecutorService workers;

    public SchedulerEngine(
            JobRepository jobRepository,
            JobExecutor jobExecutor,
            NextRunCalculator nextRunCalculator,
            @Value("${scheduler.poll-interval-millis:1000}") long pollIntervalMillis,
            @Value("${scheduler.pool-size:4}") int poolSize) {
        this.jobRepository = jobRepository;
        this.jobExecutor = jobExecutor;
        this.nextRunCalculator = nextRunCalculator;
        this.pollIntervalMillis = pollIntervalMillis;
        this.poolSize = poolSize;
    }

    @PostConstruct
    public void start() {
        poller = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "scheduler-poller");
            t.setDaemon(true);
            return t;
        });
        workers = Executors.newFixedThreadPool(poolSize, r -> {
            Thread t = new Thread(r, "scheduler-worker");
            t.setDaemon(true);
            return t;
        });
        poller.scheduleAtFixedRate(
                this::tick, pollIntervalMillis, pollIntervalMillis, TimeUnit.MILLISECONDS);
        log.info("SchedulerEngine started (poll={}ms, pool={})", pollIntervalMillis, poolSize);
    }

    @PreDestroy
    public void stop() {
        if (poller != null) {
            poller.shutdownNow();
        }
        if (workers != null) {
            workers.shutdown();
        }
        log.info("SchedulerEngine stopped");
    }

    /**
     * One poll cycle: claim due jobs and dispatch them. Exceptions are swallowed
     * and logged so a single bad tick never kills the poller.
     */
    void tick() {
        try {
            List<Job> due = claimDueJobs(Instant.now());
            for (Job job : due) {
                workers.submit(() -> runJob(job.getId()));
            }
        } catch (Exception ex) {
            log.error("Scheduler tick failed", ex);
        }
    }

    /**
     * Loads jobs due at {@code now}, advances each job's next run time and
     * persists it in a single transaction. Returning the claimed jobs guarantees
     * they will not be selected again until they next come due.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    List<Job> claimDueJobs(Instant now) {
        List<Job> due = jobRepository.findByNextRunTimeLessThanEqual(now);
        for (Job job : due) {
            Instant next = nextRunCalculator.nextRunAfter(job.getCronExpression(), now);
            job.setNextRunTime(next);
            job.setUpdatedAt(now);
        }
        jobRepository.saveAll(due);
        return due;
    }

    private void runJob(Long jobId) {
        Job job = jobRepository.findById(jobId).orElse(null);
        if (job == null) {
            return;
        }
        try {
            jobExecutor.execute(job);
        } catch (Exception ex) {
            log.error("Unexpected error executing job {}", jobId, ex);
        }
    }
}