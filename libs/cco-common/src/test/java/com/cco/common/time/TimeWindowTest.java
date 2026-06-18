package com.cco.common.time;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TimeWindowTest {

    private static final Instant START = Instant.parse("2026-06-10T00:00:00Z");
    private static final Instant END = Instant.parse("2026-06-10T01:00:00Z");

    @Test
    void containsUsesInclusiveFromExclusiveToEdges() {
        TimeWindow window = TimeWindow.closedOpen(START, END);

        assertThat(window.contains(START)).isTrue();
        assertThat(window.contains(END.minusMillis(1))).isTrue();
        assertThat(window.contains(END)).isFalse();
        assertThat(window.contains(START.minusNanos(1))).isFalse();
    }

    @Test
    void openEndedWindowsContainAndOverlapCorrectly() {
        TimeWindow since = TimeWindow.since(START);
        TimeWindow until = TimeWindow.until(END);

        assertThat(since.contains(START.plusSeconds(1))).isTrue();
        assertThat(until.contains(START.minusSeconds(1))).isTrue();
        assertThat(since.overlaps(until)).isTrue();
        assertThat(TimeWindow.allTime().overlaps(since)).isTrue();
    }

    @Test
    void adjacentWindowsDoNotOverlapAndDurationRequiresClosedBounds() {
        TimeWindow first = TimeWindow.closedOpen(START, END);
        TimeWindow second = TimeWindow.closedOpen(END, END.plusSeconds(60));

        assertThat(first.overlaps(second)).isFalse();
        assertThat(first.duration()).isEqualTo(Duration.ofHours(1));
        assertThatThrownBy(() -> TimeWindow.since(START).duration())
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejectsInvertedOrZeroLengthWindows() {
        assertThatThrownBy(() -> TimeWindow.closedOpen(END, START))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> TimeWindow.closedOpen(START, START))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
