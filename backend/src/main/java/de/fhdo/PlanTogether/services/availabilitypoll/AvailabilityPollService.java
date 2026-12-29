package de.fhdo.PlanTogether.services.availabilitypoll;

import de.fhdo.PlanTogether.converters.availabilitypoll.AvailabilityPollMapper;
import de.fhdo.PlanTogether.dto.availabilitypoll.AvailabilityPollDto;
import de.fhdo.PlanTogether.dto.availabilitypoll.PollDateDto;
import de.fhdo.PlanTogether.entities.availabilitypoll.AvailabilityPoll;
import de.fhdo.PlanTogether.entities.availabilitypoll.PollDate;
import de.fhdo.PlanTogether.entities.event.Event;
import de.fhdo.PlanTogether.exceptions.ResourceNotFoundException;
import de.fhdo.PlanTogether.repositories.availabilitypoll.AvailabilityPollRepository;
import de.fhdo.PlanTogether.repositories.availabilitypoll.PollDateRepository;
import de.fhdo.PlanTogether.repositories.EventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class AvailabilityPollService {
    private final AvailabilityPollRepository pollRepository;
    private final PollDateRepository pollDateRepository;
    private final EventRepository eventRepository;
    private final AvailabilityPollMapper pollMapper;
    private final PollAccessPolicy accessPolicy;

    public AvailabilityPollService(AvailabilityPollRepository pollRepository,
                                   PollDateRepository pollDateRepository,
                                   EventRepository eventRepository,
                                   AvailabilityPollMapper pollMapper,
                                   PollAccessPolicy accessPolicy) {
        this.pollRepository = pollRepository;
        this.pollDateRepository = pollDateRepository;
        this.eventRepository = eventRepository;
        this.pollMapper = pollMapper;
        this.accessPolicy = accessPolicy;
    }

    @Transactional
    public AvailabilityPollDto createPoll(UUID actingUserId, AvailabilityPollDto dto) {
        if (dto.getEventId() == null) {
            throw new IllegalArgumentException("A poll must have an event");
        }
        Event event = eventRepository.findById(dto.getEventId())
                .orElseThrow(() -> new ResourceNotFoundException("Event", dto.getEventId()));
        if (pollRepository.findByEventId(dto.getEventId()).isPresent()) {
            throw new IllegalStateException("This event already has a poll");   // -> 409
        }
        validateWindow(dto.getStartTime(), dto.getEndTime());
        validateTimeZone(dto.getTimeZoneId());
        Set<LocalDate> days = validateDays(dto.getPollDates());

        AvailabilityPoll poll = new AvailabilityPoll();
        poll.setStartTime(dto.getStartTime());
        poll.setEndTime(dto.getEndTime());
        poll.setTimeZoneId(dto.getTimeZoneId());
        poll.setEvent(event);
        for (LocalDate day : days) {
            poll.getPollDates().add(new PollDate(day, poll));
        }

        accessPolicy.assertCanManage(poll, actingUserId);
        return pollMapper.availabilityPollToDto(pollRepository.save(poll));
    }

    public UUID getIdByEventId(UUID eventId) {
        return pollRepository.findByEventId(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("AvailabilityPoll of event", eventId))
                .getId();
    }

    public AvailabilityPoll getEntityById(UUID pollId) {
        return pollRepository.findById(pollId)
                .orElseThrow(() -> new ResourceNotFoundException("AvailabilityPoll", pollId));
    }

    @Transactional(readOnly = true)
    public AvailabilityPollDto getPollById(UUID pollId) {
        return pollMapper.availabilityPollToDto(getEntityById(pollId));
    }

    @Transactional(readOnly = true)
    public AvailabilityPollDto getPollByEventId(UUID eventId) {
        AvailabilityPoll poll = pollRepository.findByEventId(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("AvailabilityPoll of event", eventId));
        return pollMapper.availabilityPollToDto(poll);
    }

    /**
     * Edits the polls time window and days.
     * Sent days stay/get created, missing days are deleted.
     * Marks of remaining days are kept, trimmed to the new window or removed if they are outside of it.
     * Everything is validated before anything is changed.
     */
    @Transactional
    public AvailabilityPollDto updatePoll(UUID actingUserId, AvailabilityPollDto updatedPoll) {
        AvailabilityPoll poll = getEntityById(updatedPoll.getId());
        accessPolicy.assertCanManage(poll, actingUserId);
        validateWindow(updatedPoll.getStartTime(), updatedPoll.getEndTime());
        Set<LocalDate> wanted = validateDays(updatedPoll.getPollDates());

        poll.setStartTime(updatedPoll.getStartTime());
        poll.setEndTime(updatedPoll.getEndTime());

        poll.getPollDates().removeIf(existing -> !wanted.contains(existing.getDay()));

        Set<LocalDate> existingDays = new HashSet<>();
        for (PollDate existing : poll.getPollDates()) {
            existingDays.add(existing.getDay());
            trimMarks(existing, updatedPoll.getStartTime(), updatedPoll.getEndTime());
        }
        for (LocalDate day : wanted) {
            if (!existingDays.contains(day)) {
                poll.getPollDates().add(pollDateRepository.save(new PollDate(day, poll)));
            }
        }
        return pollMapper.availabilityPollToDto(poll);
    }

    @Transactional
    public void deletePoll(UUID actingUserId, UUID pollId) {
        AvailabilityPoll poll = getEntityById(pollId);
        accessPolicy.assertCanManage(poll, actingUserId);
        pollRepository.delete(poll);
    }

    private void validateWindow(LocalTime start, LocalTime end) {
        if (start == null || end == null || !start.isBefore(end)) {
            throw new IllegalArgumentException("Start time must be before end time");
        }
        long slot = TimeRanges.SLOT.toMinutes();
        if (start.getMinute() % slot != 0 || end.getMinute() % slot != 0) {
            throw new IllegalArgumentException("Times have to be on the " + slot + "-minute grid");
        }
    }

    private void validateTimeZone(String timeZoneId) {
        if (timeZoneId == null) {
            throw new IllegalArgumentException("Time zone is missing");
        }
        try {
            ZoneId.of(timeZoneId);
        } catch (DateTimeException e) {
            throw new IllegalArgumentException("Invalid time zone: " + timeZoneId);
        }
    }

    /**
     * Returns the distinct days of the dto
     * Only the date is read, ids and marks sent by the client are ignored
     * A poll needs at least one day
     */
    private Set<LocalDate> validateDays(List<PollDateDto> pollDays) {
        if (pollDays == null) {
            throw new IllegalArgumentException("Poll days must not be null");
        }

        Set<LocalDate> days = new HashSet<>();

        for (PollDateDto pollDateDto : pollDays) {
            days.add(pollDateDto.getDay());
        }

        if (days.isEmpty() || days.contains(null)) {
            throw new IllegalArgumentException("A Poll must have at least one day");
        }
        return days;
    }

    private void trimMarks(PollDate day, LocalTime start, LocalTime end) {
        day.getAvailabilityMarks().removeIf(mark -> {
            if (!mark.getStartTime().isBefore(end) || !mark.getEndTime().isAfter(start)) {
                return true;   // outside the new window
            }
            if (mark.getStartTime().isBefore(start)) {
                mark.setStartTime(start);
            }
            if (mark.getEndTime().isAfter(end)) {
                mark.setEndTime(end);
            }
            return false;
        });
    }
}