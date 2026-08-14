package org.job.scheduler.scheduler;

import com.cronutils.model.CronType;
import com.cronutils.model.definition.CronDefinition;
import com.cronutils.model.definition.CronDefinitionBuilder;
import com.cronutils.model.time.ExecutionTime;
import com.cronutils.parser.CronParser;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Computes the next fire time for a cron expression using cron-utils.
 *
 * <p>Uses the UNIX cron flavour extended to six fields
 * ({@code second minute hour day-of-month month day-of-week}). cron-utils parses
 * the expression into a per-field model and, given a reference instant,
 * {@link ExecutionTime#nextExecution(ZonedDateTime)} walks forward to the
 * smallest future time that satisfies every field constraint, carrying over
 * across minute/hour/day/month boundaries as needed.
 */
@Component
public class NextRunCalculator {

    private final CronParser parser;
    private final ZoneId zone;

    public NextRunCalculator() {
        this(ZoneId.systemDefault());
    }

    public NextRunCalculator(ZoneId zone) {
        CronDefinition definition =
                CronDefinitionBuilder.instanceDefinitionFor(CronType.SPRING53);
        this.parser = new CronParser(definition);
        this.zone = zone;
    }

    /**
     * Validates a cron expression, throwing {@link IllegalArgumentException} if
     * it cannot be parsed.
     */
    public void validate(String cronExpression) {
        parse(cronExpression);
    }

    /**
     * Returns the first fire time strictly after {@code from}.
     *
     * @throws IllegalArgumentException if the expression is invalid or has no
     *     future execution
     */
    public Instant nextRunAfter(String cronExpression, Instant from) {
        ExecutionTime executionTime = ExecutionTime.forCron(parse(cronExpression));
        ZonedDateTime reference = ZonedDateTime.ofInstant(from, zone);
        Optional<ZonedDateTime> next = executionTime.nextExecution(reference);
        return next
                .map(ZonedDateTime::toInstant)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Cron expression has no future execution: " + cronExpression));
    }

    private com.cronutils.model.Cron parse(String cronExpression) {
        if (cronExpression == null || cronExpression.isBlank()) {
            throw new IllegalArgumentException("Cron expression must not be blank");
        }
        try {
            com.cronutils.model.Cron cron = parser.parse(cronExpression.trim());
            cron.validate();
            return cron;
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(
                    "Invalid cron expression: " + cronExpression, ex);
        }
    }
}