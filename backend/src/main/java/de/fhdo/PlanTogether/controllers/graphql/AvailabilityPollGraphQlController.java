package de.fhdo.PlanTogether.controllers.graphql;

import de.fhdo.PlanTogether.converters.UserMapper;
import de.fhdo.PlanTogether.converters.availabilitypoll.PollDateMapper;
import de.fhdo.PlanTogether.dto.availabilitypoll.AvailabilityMarkDto;
import de.fhdo.PlanTogether.dto.availabilitypoll.AvailabilityPollDto;
import de.fhdo.PlanTogether.dto.availabilitypoll.DateSuggestionDto;
import de.fhdo.PlanTogether.dto.availabilitypoll.OverlapSlotDto;
import de.fhdo.PlanTogether.dto.availabilitypoll.PollDateDto;
import de.fhdo.PlanTogether.dto.event.EventDto;
import de.fhdo.PlanTogether.dto.user.UserDto;
import de.fhdo.PlanTogether.entities.availabilitypoll.PollDate;
import de.fhdo.PlanTogether.exceptions.ResourceNotFoundException;
import de.fhdo.PlanTogether.repositories.UserRepository;
import de.fhdo.PlanTogether.repositories.availabilitypoll.PollDateRepository;
import de.fhdo.PlanTogether.services.availabilitypoll.AvailabilityAnalysisService;
import de.fhdo.PlanTogether.services.availabilitypoll.AvailabilityMarkService;
import de.fhdo.PlanTogether.services.availabilitypoll.AvailabilityPollService;
import de.fhdo.PlanTogether.services.event.EventService;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.StreamSupport;

@Controller
public class AvailabilityPollGraphQlController {

    private final AvailabilityPollService pollService;
    private final AvailabilityMarkService markService;
    private final AvailabilityAnalysisService analysisService;
    private final EventService eventService;
    private final PollDateRepository pollDateRepository;
    private final PollDateMapper pollDateMapper;
    private final UserRepository userRepository;
    private final UserMapper userMapper;

    public AvailabilityPollGraphQlController(
            AvailabilityPollService pollService,
            AvailabilityMarkService markService,
            AvailabilityAnalysisService analysisService,
            EventService eventService,
            PollDateRepository pollDateRepository,
            PollDateMapper pollDateMapper,
            UserRepository userRepository,
            UserMapper userMapper
    ) {
        this.pollService = pollService;
        this.markService = markService;
        this.analysisService = analysisService;
        this.eventService = eventService;
        this.pollDateRepository = pollDateRepository;
        this.pollDateMapper = pollDateMapper;
        this.userRepository = userRepository;
        this.userMapper = userMapper;
    }

    // ############ QUERIES ############ //

    @QueryMapping
    public AvailabilityPollDto getPoll(@Argument UUID eventId) {
        return pollService.getPollByEventId(eventId);
    }

    @QueryMapping
    public List<OverlapSlotDto> getGroupMarks(@Argument UUID pollId) {
        return analysisService.getOverlapSlots(pollId);
    }

    @QueryMapping
    public List<PollDateDto> getUserMarks(@Argument UUID pollId, @Argument UUID userId) {
        return markService.getMarksByUser(pollId, userId);
    }

    @QueryMapping
    public List<DateSuggestionDto> getSuggestions(@Argument UUID pollId, @Argument int max) {
        return analysisService.suggest(pollId, max);
    }

    // ############ MUTATIONS ############ //

    @MutationMapping
    public AvailabilityPollDto createPoll(
            @Argument UUID eventId,
            @Argument CreatePollInput input
    ) {
        AvailabilityPollDto dto = new AvailabilityPollDto();
        dto.setEventId(eventId);
        dto.setStartTime(input.startTime());
        dto.setEndTime(input.endTime());
        dto.setTimeZoneId(input.timeZoneId());
        dto.setPollDates(toPollDateDtos(input.pollDates()));
        return pollService.createPoll(null, dto);
    }

    @MutationMapping
    public AvailabilityPollDto updatePoll(
            @Argument UUID pollId,
            @Argument UpdatePollInput input
    ) {
        AvailabilityPollDto dto = new AvailabilityPollDto();
        dto.setId(pollId);
        dto.setStartTime(input.startTime());
        dto.setEndTime(input.endTime());
        dto.setPollDates(toPollDateDtos(input.pollDates()));
        return pollService.updatePoll(null, dto);
    }

    @MutationMapping
    public boolean deletePoll(@Argument UUID pollId) {
        pollService.deletePoll(null, pollId);
        return true;
    }

    @MutationMapping
    public List<PollDateDto> updateUserMarks(
            @Argument UUID pollId,
            @Argument UUID userId,
            @Argument List<PollDateMarksInput> markedDays
    ) {
        return markService.setAvailability(pollId, userId, toMarkedDayDtos(markedDays));
    }

    // ############ FIELD RESOLVERS ############ //

    @SchemaMapping(typeName = "AvailabilityPoll", field = "event")
    public EventDto event(AvailabilityPollDto poll) {
        return eventService.getEvent(poll.getEventId());
    }

    @SchemaMapping(typeName = "AvailabilityPoll", field = "groupMarks")
    public List<OverlapSlotDto> pollGroupMarks(AvailabilityPollDto poll) {
        return analysisService.getOverlapSlots(poll.getId());
    }

    @SchemaMapping(typeName = "AvailabilityPoll", field = "suggestions")
    public List<DateSuggestionDto> pollSuggestions(AvailabilityPollDto poll, @Argument int max) {
        return analysisService.suggest(poll.getId(), max);
    }

    @SchemaMapping(typeName = "PollDate", field = "poll")
    public AvailabilityPollDto poll(PollDateDto pollDate) {
        return pollService.getPollById(pollDate.getPollId());
    }

    @Transactional(readOnly = true)
    @SchemaMapping(typeName = "AvailabilityMark", field = "pollDate")
    public PollDateDto pollDate(AvailabilityMarkDto mark) {
        PollDate entity = pollDateRepository.findById(mark.getPollDateId())
                .orElseThrow(() -> new ResourceNotFoundException("PollDate", mark.getPollDateId()));
        return pollDateMapper.pollDateToDto(entity);
    }

    @SchemaMapping(typeName = "OverlapSlot", field = "users")
    public List<UserDto> overlapSlotUsers(OverlapSlotDto slot) {
        return resolveUsers(slot.getUserIds());
    }

    @SchemaMapping(typeName = "DateSuggestion", field = "users")
    public List<UserDto> suggestionUsers(DateSuggestionDto suggestion) {
        return resolveUsers(suggestion.getUserIds());
    }

    // ############ MAPPING HELPERS ############ //

    private List<UserDto> resolveUsers(Set<UUID> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return List.of();
        }
        return StreamSupport.stream(userRepository.findAllById(userIds).spliterator(), false)
                .map(userMapper::userToDto)
                .toList();
    }

    private List<PollDateDto> toPollDateDtos(List<PollDateDayInput> inputs) {
        if (inputs == null) {
            return null;
        }
        List<PollDateDto> result = new ArrayList<>(inputs.size());
        for (PollDateDayInput dayInput : inputs) {
            PollDateDto dto = new PollDateDto();
            dto.setDay(dayInput != null ? dayInput.day() : null);
            result.add(dto);
        }
        return result;
    }

    private List<PollDateDto> toMarkedDayDtos(List<PollDateMarksInput> inputs) {
        if (inputs == null) {
            return null;
        }
        List<PollDateDto> result = new ArrayList<>(inputs.size());
        for (PollDateMarksInput dayInput : inputs) {
            PollDateDto dayDto = new PollDateDto();
            dayDto.setId(dayInput.id());
            if (dayInput.availabilityMarks() != null) {
                List<AvailabilityMarkDto> marks = new ArrayList<>(dayInput.availabilityMarks().size());
                for (AvailabilityMarkInput markInput : dayInput.availabilityMarks()) {
                    AvailabilityMarkDto markDto = new AvailabilityMarkDto();
                    markDto.setStartTime(markInput.startTime());
                    markDto.setEndTime(markInput.endTime());
                    marks.add(markDto);
                }
                dayDto.setAvailabilityMarks(marks);
            }
            result.add(dayDto);
        }
        return result;
    }

    public record PollDateDayInput(LocalDate day) {
    }

    public record CreatePollInput(
            LocalTime startTime,
            LocalTime endTime,
            String timeZoneId,
            List<PollDateDayInput> pollDates
    ) {
    }

    public record UpdatePollInput(
            LocalTime startTime,
            LocalTime endTime,
            List<PollDateDayInput> pollDates
    ) {
    }

    public record AvailabilityMarkInput(LocalTime startTime, LocalTime endTime) {
    }

    public record PollDateMarksInput(UUID id, List<AvailabilityMarkInput> availabilityMarks) {
    }
}
