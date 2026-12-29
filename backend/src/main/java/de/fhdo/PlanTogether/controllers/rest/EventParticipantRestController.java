package de.fhdo.PlanTogether.controllers.rest;

import de.fhdo.PlanTogether.dto.eventparticipant.EventParticipantDto;
import de.fhdo.PlanTogether.entities.eventparticipant.AttendanceStatus;
import de.fhdo.PlanTogether.services.eventparticipant.EventParticipantService;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(
    value = "/api",
    produces = {
        MediaType.APPLICATION_JSON_VALUE,
        MediaType.APPLICATION_XML_VALUE
    }
)
public class EventParticipantRestController {

    private final EventParticipantService participantService;

    public EventParticipantRestController(
            EventParticipantService participantService) {
        this.participantService = participantService;
    }

    // 1. Retrieve participants of an event
    @GetMapping("/events/{eventId}/participants")
    public List<EventParticipantDto> getParticipants(
            @PathVariable UUID eventId) {

        return participantService
                .getParticipantsByEvent(eventId);
    }

    // 2. Invite a participant
    @PostMapping(
        value = "/events/{eventId}/participants",
        consumes = {
            MediaType.APPLICATION_JSON_VALUE,
            MediaType.APPLICATION_XML_VALUE
        }
    )
    @ResponseStatus(HttpStatus.CREATED)
    public EventParticipantDto inviteParticipant(
            @PathVariable UUID eventId,
            @RequestBody InviteParticipantRequest request) {

        return participantService.inviteParticipant(
                eventId, request.userId());
    }

    // 3. Accept or decline an invitation
    @PatchMapping(
        value = "/events/{eventId}/participants/{userId}",
        consumes = {
            MediaType.APPLICATION_JSON_VALUE,
            MediaType.APPLICATION_XML_VALUE
        }
    )
    public EventParticipantDto updateStatus(
            @PathVariable UUID eventId,
            @PathVariable UUID userId,
            @RequestBody UpdateStatusRequest request) {

        if (request.status() == null) {
            throw new IllegalArgumentException(
                    "Attendance status is required");
        }

        return switch (request.status()) {

            case CONFIRMED ->
                participantService.acceptInvitation(
                        eventId, userId);

            case DECLINED ->
                participantService.declineInvitation(
                        eventId, userId);

            default ->
                throw new IllegalArgumentException(
                    "Status must be CONFIRMED or DECLINED");
        };
    }

    // 4. Retrieve invitations received by a user
    @GetMapping("/users/{userId}/event-invitations")
    public List<EventParticipantDto> getUserInvitations(
            @PathVariable UUID userId) {

        return participantService
                .getInvitationsByUser(userId);
    }

    // Request DTOs
    public record InviteParticipantRequest(UUID userId) {}

    public record UpdateStatusRequest(
            AttendanceStatus status) {}
}