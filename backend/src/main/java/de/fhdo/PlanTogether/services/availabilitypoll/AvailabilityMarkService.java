package de.fhdo.PlanTogether.services.availabilitypoll;

import de.fhdo.PlanTogether.converters.availabilitypoll.PollDateMapper;
import de.fhdo.PlanTogether.dto.availabilitypoll.AvailabilityMarkDto;
import de.fhdo.PlanTogether.dto.availabilitypoll.PollDateDto;
import de.fhdo.PlanTogether.entities.availabilitypoll.AvailabilityMark;
import de.fhdo.PlanTogether.entities.availabilitypoll.AvailabilityPoll;
import de.fhdo.PlanTogether.entities.availabilitypoll.PollDate;
import de.fhdo.PlanTogether.entities.user.User;
import de.fhdo.PlanTogether.exceptions.ResourceNotFoundException;
import de.fhdo.PlanTogether.repositories.availabilitypoll.AvailabilityMarkRepository;
import de.fhdo.PlanTogether.repositories.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AvailabilityMarkService {
    private final AvailabilityMarkRepository markRepository;
    private final UserRepository userRepository;
    private final AvailabilityPollService pollService;
    private final PollDateMapper pollDateMapper;

    public AvailabilityMarkService(AvailabilityMarkRepository markRepository,
                                   UserRepository userRepository,
                                   AvailabilityPollService pollService,
                                   PollDateMapper pollDateMapper) {
        this.markRepository = markRepository;
        this.userRepository = userRepository;
        this.pollService = pollService;
        this.pollDateMapper = pollDateMapper;
    }

    @Transactional(readOnly = true)
    public List<PollDateDto> getMarksByUser(UUID pollId, UUID userId) {
        userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        AvailabilityPoll poll = pollService.getEntityById(pollId);
        return poll.getPollDates().stream()
                .sorted(Comparator.comparing(PollDate::getDay))
                .map(pollDateMapper::pollDateToDto)
                .map(day -> onlyMarksOf(day, userId)).toList();
    }

    /**
     * Replaces ALL marks of the user in this poll with the given ones
     * Every day that is not given is cleared for the user
     * Overlapping or touching ranges of a day are merged
     *
     * Validates everything before changing anything
     * If one mark is invalid, nothing is saved.
     *
     * @return the marks of the user after the changes
     */
    @Transactional
    public List<PollDateDto> setAvailability(UUID pollId, UUID userId,
                                                     List<PollDateDto> days) {
        if (days == null) {
            throw new IllegalArgumentException("No days given (null)");
        }

        AvailabilityPoll poll = pollService.getEntityById(pollId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        Map<UUID, PollDate> pollDates = poll.getPollDates().stream()
                .collect(Collectors.toMap(PollDate::getId, day -> day));

        // validate everything
        Map<UUID, List<TimeRanges.Range>> target = new HashMap<>();
        for (PollDateDto day : days) {
            if (day.getId() == null) {
                throw new IllegalArgumentException("A day needs its id.");
            }
            if (!pollDates.containsKey(day.getId())) {
                throw new ResourceNotFoundException("PollDate", day.getId());   // unknown or from another poll
            }
            if (target.containsKey(day.getId())) {
                throw new IllegalArgumentException("Day " + day.getId() + " was given twice.");
            }
            List<TimeRanges.Range> ranges = new ArrayList<>();
            if (day.getAvailabilityMarks() != null) {
                for (AvailabilityMarkDto mark : day.getAvailabilityMarks()) {
                    ranges.add(validatedRange(poll, mark));
                }
            }
            target.put(day.getId(), TimeRanges.normalize(ranges));
        }

        // apply to every day of the poll
        return poll.getPollDates().stream()
                .sorted(Comparator.comparing(PollDate::getDay))
                .map(day -> {
                    replaceMarks(day, user, target.getOrDefault(day.getId(), List.of()));
                    return onlyMarksOf(pollDateMapper.pollDateToDto(day), userId);
                })
                .toList();
    }

    private void replaceMarks(PollDate pollDate, User user, List<TimeRanges.Range> target) {
        List<AvailabilityMark> existing = pollDate.getAvailabilityMarks().stream()
                .filter(mark -> mark.getUser().getId().equals(user.getId()))
                .toList();
        List<TimeRanges.Range> existingRanges = existing.stream()
                .map(mark -> new TimeRanges.Range(mark.getStartTime(), mark.getEndTime()))
                .sorted(Comparator.comparing(TimeRanges.Range::start))
                .toList();
        if (existingRanges.equals(target)) {
            return;
        }

        existing.forEach(pollDate.getAvailabilityMarks()::remove);
        markRepository.deleteAll(existing);

        for (TimeRanges.Range range : target) {
            AvailabilityMark saved = markRepository.save(
                    new AvailabilityMark(range.start(), range.end(), pollDate, user));
            pollDate.getAvailabilityMarks().add(saved);
        }
    }

    private TimeRanges.Range validatedRange(AvailabilityPoll poll, AvailabilityMarkDto mark) {
        LocalTime start = mark.getStartTime();
        LocalTime end = mark.getEndTime();
        if (start == null || end == null || !start.isBefore(end)) {
            throw new IllegalArgumentException("A mark needs a start time before its end time.");
        }
        if (!TimeRanges.isOnGrid(start) || !TimeRanges.isOnGrid(end)) {
            throw new IllegalArgumentException("Mark times must be on the "
                    + TimeRanges.SLOT.toMinutes() + "-minute grid.");
        }
        if (start.isBefore(poll.getStartTime()) || end.isAfter(poll.getEndTime())) {
            throw new IllegalArgumentException("Mark " + start + "-" + end + " is outside of the poll's time window.");
        }
        return new TimeRanges.Range(start, end);
    }

    private PollDateDto onlyMarksOf(PollDateDto day, UUID userId) {
        day.getAvailabilityMarks().removeIf(mark -> !mark.getUser().getId().equals(userId));
        return day;
    }
}
