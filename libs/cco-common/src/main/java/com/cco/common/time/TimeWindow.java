package com.cco.common.time;

import java.time.Duration;
import java.time.Instant;

public record TimeWindow(Instant from, Instant to) {

    public TimeWindow {
        if (from != null && to != null && !from.isBefore(to)) {
            throw new IllegalArgumentException("from must be before to");
        }
    }

    public static TimeWindow closedOpen(Instant from, Instant to) {
        return new TimeWindow(from, to);
    }

    public static TimeWindow since(Instant from) {
        return new TimeWindow(from, null);
    }

    public static TimeWindow until(Instant to) {
        return new TimeWindow(null, to);
    }

    public static TimeWindow allTime() {
        return new TimeWindow(null, null);
    }

    public boolean contains(Instant instant) {
        if (instant == null) {
            return false;
        }
        boolean afterFrom = from == null || !instant.isBefore(from);
        boolean beforeTo = to == null || instant.isBefore(to);
        return afterFrom && beforeTo;
    }

    public boolean overlaps(TimeWindow other) {
        Instant thisStart = from == null ? Instant.MIN : from;
        Instant thisEnd = to == null ? Instant.MAX : to;
        Instant otherStart = other.from == null ? Instant.MIN : other.from;
        Instant otherEnd = other.to == null ? Instant.MAX : other.to;
        return thisStart.isBefore(otherEnd) && otherStart.isBefore(thisEnd);
    }

    public Duration duration() {
        if (from == null || to == null) {
            throw new IllegalStateException("open-ended window has no finite duration");
        }
        return Duration.between(from, to);
    }
}
