package de.fhdo.PlanTogether.services.availabilitypoll;

import de.fhdo.PlanTogether.dto.availabilitypoll.DateSuggestionDto;
import de.fhdo.PlanTogether.dto.availabilitypoll.OverlapSlotDto;
import de.fhdo.PlanTogether.entities.availabilitypoll.AvailabilityMark;
import de.fhdo.PlanTogether.entities.availabilitypoll.AvailabilityPoll;
import de.fhdo.PlanTogether.entities.availabilitypoll.PollDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class AvailabilityAnalysisService {

    private final AvailabilityPollService pollService;

    public AvailabilityAnalysisService(AvailabilityPollService pollService) {
        this.pollService = pollService;
    }

    /**
     * For the second table:
     * returns all slots for which at least one user is available, sorted by time
     * slots missing in the list have 0 users
     */
    @Transactional(readOnly = true)
    public List<OverlapSlotDto> getOverlapSlots(UUID pollId) {
        AvailabilityPoll poll = pollService.getEntityById(pollId);
        List<LocalTime> slotStarts = TimeRanges.slotStarts(poll.getStartTime(), poll.getEndTime());
        List<OverlapSlotDto> result = new ArrayList<>();

        poll.getPollDates().stream()
                .sorted(Comparator.comparing(PollDate::getDay))
                .forEach(day -> {
                    List<Set<UUID>> perSlot = usersPerSlot(day, slotStarts);
                    for (int i = 0; i < slotStarts.size(); i++) {
                        if (!perSlot.get(i).isEmpty()) {
                            LocalTime slotStart = slotStarts.get(i);
                            result.add(new OverlapSlotDto(
                                    day.getDay().atTime(slotStart),
                                    day.getDay().atTime(slotStart.plus(TimeRanges.SLOT)),
                                    perSlot.get(i)));
                        }
                    }
                });

        return result;
    }

    /**
     * Best Timeslot suggestions for an event
     * Sorted by: amount of users > timeslot length > start date
     */
    @Transactional(readOnly = true)
    public List<DateSuggestionDto> suggest(UUID pollId, int maxResults) {
        if (maxResults < 1) {
            throw new IllegalArgumentException("max must be at least 1");
        }

        AvailabilityPoll poll = pollService.getEntityById(pollId);
        List<LocalTime> starts = TimeRanges.slotStarts(poll.getStartTime(), poll.getEndTime());
        List<DateSuggestionDto> all = new ArrayList<>();

        for (PollDate day : poll.getPollDates()) {
            List<Set<UUID>> perSlot = usersPerSlot(day, starts);
            DateSuggestionDto last = null;

            for (int i = 0; i < starts.size(); i++) {
                Set<UUID> users = perSlot.get(i);
                if (users.isEmpty()) {
                    last = null;
                    continue;
                }

                LocalDateTime slotEnd = day.getDay().atTime(starts.get(i).plus(TimeRanges.SLOT));
                if (last != null && last.getAvailableCount() == users.size()) {
                    last.setEnd(slotEnd);
                } else {
                    last = new DateSuggestionDto(
                            day.getDay().atTime(starts.get(i)),
                            slotEnd,
                            poll.getTimeZoneId(),
                            users);
                    all.add(last);
                }
            }
        }

        return all.stream()
                .sorted(Comparator
                        .comparingInt(DateSuggestionDto::getAvailableCount).reversed()
                        .thenComparing(AvailabilityAnalysisService::lengthInMinutes, Comparator.reverseOrder())
                        .thenComparing(DateSuggestionDto::getStart))
                .limit(maxResults)
                .toList();
    }

    private static long lengthInMinutes(DateSuggestionDto suggestion) {
        return Duration.between(suggestion.getStart(), suggestion.getEnd()).toMinutes();
    }

    private List<Set<UUID>> usersPerSlot(PollDate day, List<LocalTime> starts) {
        List<Set<UUID>> result = new ArrayList<>();
        for (LocalTime slotStart : starts) {
            LocalTime slotEnd = slotStart.plus(TimeRanges.SLOT);
            Set<UUID> users = new HashSet<>();
            for (AvailabilityMark mark : day.getAvailabilityMarks()) {
                if (!mark.getStartTime().isAfter(slotStart) && !mark.getEndTime().isBefore(slotEnd)) {
                    users.add(mark.getUser().getId());
                }
            }
            result.add(users);
        }
        return result;
    }
}
