package org.job.scheduler.scheduler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class NextRunCalculatorTest {

    private final NextRunCalculator calculator = new NextRunCalculator(ZoneOffset.UTC);

    @Test
    void computesNextFiveMinuteBoundary() {
        // Every 5 minutes at second 0.
        Instant from = Instant.parse("2026-01-01T10:02:00Z");

        Instant next = calculator.nextRunAfter("0 */5 * * * *", from);

        assertThat(next).isEqualTo(Instant.parse("2026-01-01T10:05:00Z"));
    }

    @Test
    void carriesOverAcrossHourBoundary() {
        Instant from = Instant.parse("2026-01-01T10:58:30Z");

        Instant next = calculator.nextRunAfter("0 */5 * * * *", from);

        assertThat(next).isEqualTo(Instant.parse("2026-01-01T11:00:00Z"));
    }

    @Test
    void everySecondAdvancesByOneSecond() {
        Instant from = Instant.parse("2026-01-01T10:00:00Z");

        Instant next = calculator.nextRunAfter("* * * * * *", from);

        assertThat(next).isEqualTo(Instant.parse("2026-01-01T10:00:01Z"));
    }

    @Test
    void invalidExpressionThrows() {
        assertThatThrownBy(() -> calculator.nextRunAfter("not-a-cron", Instant.now()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void blankExpressionThrows() {
        assertThatThrownBy(() -> calculator.validate("  "))
                .isInstanceOf(IllegalArgumentException.class);
    }
}