package de.fhdo.PlanTogether.services.availabilitypoll;

import java.time.Duration;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

// Helpers for the slot grid of an availability poll
public final class TimeRanges {
    static final Duration SLOT = Duration.ofMinutes(30);

    record Range(LocalTime start, LocalTime end) {
    }

    private TimeRanges() {
    }

    public static boolean isOnGrid(LocalTime time) {
        return time.getNano() == 0 && time.toSecondOfDay() % SLOT.toSeconds() == 0;
    }

    /**
     * Sorts ranges and merges overlapping or touching ones
     * eg 10:00-11:00 and 10:30-12:00 become 10:00-12:00
     */
    public static List<Range> normalize(List<Range> ranges) {
        List<Range> result = new ArrayList<>();
        for (Range range : ranges.stream().sorted(Comparator.comparing(Range::start)).toList()) {
            if (!result.isEmpty() && !range.start().isAfter(result.getLast().end())) {
                Range last = result.removeLast();
                LocalTime end = range.end().isAfter(last.end()) ? range.end() : last.end();
                result.add(new Range(last.start(), end));
            } else {
                result.add(range);
            }
        }
        return result;
    }

    /**
     * Converts slot start times into sorted ranges (for HTML checkboxes)
     * eg (10:00, 10:30, 11:30 becomes 10:00-11:00 and 11:30-12:00)
     * Duplicates are ignored
     */
    public static List<Range> fromSlotStarts(Collection<LocalTime> slotStarts) {
        List<LocalTime> sorted = slotStarts.stream().distinct().sorted().toList();
        List<Range> result = new ArrayList<>();
        LocalTime rangeStart = null;
        LocalTime rangeEnd = null;

        for (LocalTime slotStart : sorted) {
            if (rangeStart == null || !slotStart.equals(rangeEnd)) {
                if (rangeStart != null) {
                    result.add(new Range(rangeStart, rangeEnd));
                }
                rangeStart = slotStart;
            }
            rangeEnd = slotStart.plus(SLOT);
        }
        if (rangeStart != null) {
            result.add(new Range(rangeStart, rangeEnd));
        }
        return result;
    }

    /**
     * Returns the slot start times within a time window.
     * eg for 09:00-11:00 with 30-min slots: [09:00, 09:30, 10:00, 10:30]
     */
    public static List<LocalTime> slotStarts(LocalTime windowStart, LocalTime windowEnd) {
        List<LocalTime> starts = new ArrayList<>();
        LocalTime current = windowStart;
        while (true) {
            LocalTime end = current.plus(SLOT);
            if (!end.isAfter(current) || end.isAfter(windowEnd)) {
                break;
            }
            starts.add(current);
            current = end;
        }
        return starts;
    }
}
