package de.fhdo.PlanTogether.controllers.rest;

import de.fhdo.PlanTogether.bootstrap.DummyDataBootstrap;
import de.fhdo.PlanTogether.dto.availabilitypoll.*;
import de.fhdo.PlanTogether.exceptions.ResourceNotFoundException;
import de.fhdo.PlanTogether.services.availabilitypoll.AvailabilityAnalysisService;
import de.fhdo.PlanTogether.services.availabilitypoll.AvailabilityMarkService;
import de.fhdo.PlanTogether.services.availabilitypoll.AvailabilityPollService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(
        value="api/availability-poll",
        produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
public class AvailabilityPollController {
    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;
    private static final String XML = MediaType.APPLICATION_XML_VALUE;

    private final AvailabilityPollService pollService;
    private final AvailabilityMarkService markService;
    private final AvailabilityAnalysisService analysisService;
    private final DummyDataBootstrap bootstrap;

    public AvailabilityPollController(
            AvailabilityPollService pollService,
            AvailabilityMarkService markService,
            AvailabilityAnalysisService analysisService,
            DummyDataBootstrap bootstrap
    ) {
        this.pollService = pollService;
        this.markService = markService;
        this.analysisService = analysisService;
        this.bootstrap = bootstrap;
    }

    // Temporary Lab 7 helper endpoint so the availability page can load the seeded
    // demo event/user without manually copying generated UUIDs into the URL
    @GetMapping("/demo")
    @ResponseStatus(HttpStatus.OK)
    public DemoContextDto getDemoContext() {
        if (bootstrap.getEventId() == null) {
            throw new ResourceNotFoundException("Demo AvailabilityPoll", UUID.randomUUID());
        }
        return new DemoContextDto(
                bootstrap.getEventId(),
                bootstrap.getPollId(),
                bootstrap.getAliceId()
        );
    }

    public record DemoContextDto(UUID eventId, UUID pollId, UUID userId) {
    }

    // ############ POLL ############ //

    @PostMapping(value = "/events/{eventId}", consumes = {JSON, XML})
    @ResponseStatus(HttpStatus.CREATED)
    public AvailabilityPollDto createPoll(
            @PathVariable UUID eventId,
            @RequestBody AvailabilityPollDto dto
    ) {
        dto.setEventId(eventId);
        // acting user required only for restriction
        return pollService.createPoll(null, dto);
    }

    @GetMapping(value = "/events/{eventId}")
    @ResponseStatus(HttpStatus.OK)
    public AvailabilityPollDto getPoll(@PathVariable UUID eventId) {
        return pollService.getPollByEventId(eventId);
    }

    /**
     * updates poll's timeframe and days only
     * does not update marks, only adjusts them to the new timeframe and days
     */
    @PutMapping(value = "/{pollId}", consumes = {JSON, XML})
    public AvailabilityPollDto updatePoll(@PathVariable UUID pollId, @RequestBody AvailabilityPollDto updatedPoll) {
        updatedPoll.setId(pollId);
        return pollService.updatePoll(null, updatedPoll);
    }

    @DeleteMapping("/{pollId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePoll(@PathVariable UUID pollId) {
        // acting user required only for restriction
        pollService.deletePoll(null, pollId);
    }

    // ############ MARKS ############ //

    @GetMapping("/{pollId}/groupMarks")
    public List<OverlapSlotDto> getGroupMarks(@PathVariable UUID pollId) {
        return analysisService.getOverlapSlots(pollId);
    }

    @GetMapping("/{pollId}/users/{userId}/marks")
    @ResponseStatus(HttpStatus.OK)
    public List<PollDateDto> getUserMarks(@PathVariable UUID pollId, @PathVariable UUID userId) {
        return markService.getMarksByUser(pollId, userId);
    }

    @PutMapping(value = "/{pollId}/users/{userId}/marks", consumes = {JSON, XML})
    @ResponseStatus(HttpStatus.OK)
    public List<PollDateDto> updateUserMarks(
            @PathVariable UUID pollId,
            @PathVariable UUID userId,
            @RequestBody List<PollDateDto> markedDays
    ) {
        return markService.setAvailability(pollId, userId, markedDays);
    }

    // ############ SUGGESTIONS ############ //

    @GetMapping("/{pollId}/suggestions")
    @ResponseStatus(HttpStatus.OK)
    public List<DateSuggestionDto> getSuggestions(@PathVariable UUID pollId, @RequestParam(defaultValue = "3") int max) {
        return analysisService.suggest(
                pollId,
                max
        );
    }
}
