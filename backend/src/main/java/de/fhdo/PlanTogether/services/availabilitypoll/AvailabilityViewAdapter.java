package de.fhdo.PlanTogether.services.availabilitypoll;

import de.fhdo.PlanTogether.dto.availabilitypoll.AvailabilityMarkDto;
import de.fhdo.PlanTogether.dto.availabilitypoll.OverlapSlotDto;
import de.fhdo.PlanTogether.dto.availabilitypoll.PollDateDto;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.*;

/**
 * Adapter between the HTML/Thymeleaf view layer and the domain services.
 * Handles the conversion of flat HTML checkbox values to/from the DTO
 * structures that the domain services expect.
 *
 * Not used by the REST controller — only by the ViewController.
 */
@Service
public class AvailabilityViewAdapter {

    private final AvailabilityPollService pollService;
    private final AvailabilityMarkService markService;
    private final AvailabilityAnalysisService analysisService;

    public AvailabilityViewAdapter(AvailabilityPollService pollService,
                                   AvailabilityMarkService markService,
                                   AvailabilityAnalysisService analysisService) {
        this.pollService = pollService;
        this.markService = markService;
        this.analysisService = analysisService;
    }

    /**
     * Parses HTML checkbox values ("&lt;pollDateId&gt;|HH:mm"), converts them
     * to merged mark ranges, and saves the user's availability.
     */
    public void saveFromCheckboxes(UUID pollId, UUID userId, List<String> checkboxValues) {
        Map<UUID, List<LocalTime>> byDay = parseCheckboxValues(pollId, checkboxValues);

        List<PollDateDto> days = byDay.entrySet().stream().map(entry -> {
            PollDateDto day = new PollDateDto();
            day.setId(entry.getKey());
            day.setAvailabilityMarks(
                    TimeRanges.fromSlotStarts(entry.getValue()).stream().map(range -> {
                        AvailabilityMarkDto mark = new AvailabilityMarkDto();
                        mark.setStartTime(range.start());
                        mark.setEndTime(range.end());
                        return mark;
                    }).toList());
            return day;
        }).toList();

        markService.setAvailability(pollId, userId, days);
    }

    /**
     * Returns the slot start times that the user has marked as available,
     * grouped by PollDate ID — ready for Thymeleaf checkbox rendering.
     */
    public Map<UUID, Set<LocalTime>> checkedSlots(UUID pollId, UUID userId) {
        List<PollDateDto> days = markService.getMarksByUser(pollId, userId);
        Map<UUID, Set<LocalTime>> checked = new HashMap<>();

        for (PollDateDto day : days) {
            Set<LocalTime> slots = new HashSet<>();
            if (day.getAvailabilityMarks() != null) {
                for (AvailabilityMarkDto mark : day.getAvailabilityMarks()) {
                    for (LocalTime t = mark.getStartTime();
                         t.isBefore(mark.getEndTime());
                         t = t.plus(TimeRanges.SLOT)) {
                        slots.add(t);
                    }
                }
            }
            checked.put(day.getId(), slots);
        }
        return checked;
    }

    /**
     * Returns the overlap count per day and slot start time — ready for the
     * Thymeleaf group-availability table.
     */
    public Map<LocalDate, Map<LocalTime, Integer>> overlapByDayAndTime(UUID pollId) {
        Map<LocalDate, Map<LocalTime, Integer>> overlap = new HashMap<>();
        for (OverlapSlotDto slot : analysisService.getOverlapSlots(pollId)) {
            overlap.computeIfAbsent(slot.getStart().toLocalDate(), d -> new HashMap<>())
                    .put(slot.getStart().toLocalTime(), slot.getAvailableCount());
        }
        return overlap;
    }

    /**
     * Parses checkbox values "pollDateId|HH:mm" into a map.
     * Every PollDate of the poll starts with an empty list so unchecked days get cleared.
     */
    private Map<UUID, List<LocalTime>> parseCheckboxValues(UUID pollId, List<String> values) {
        Map<UUID, List<LocalTime>> byDay = new HashMap<>();
        pollService.getPollById(pollId).getPollDates()
                .forEach(day -> byDay.put(day.getId(), new ArrayList<>()));

        for (String value : values) {
            try {
                String[] parts = value.split("\\|");
                byDay.computeIfAbsent(UUID.fromString(parts[0]), id -> new ArrayList<>())
                        .add(LocalTime.parse(parts[1]));
            } catch (IllegalArgumentException | DateTimeParseException | ArrayIndexOutOfBoundsException e) {
                throw new IllegalArgumentException("Invalid slot: " + value);
            }
        }
        return byDay;
    }
}
