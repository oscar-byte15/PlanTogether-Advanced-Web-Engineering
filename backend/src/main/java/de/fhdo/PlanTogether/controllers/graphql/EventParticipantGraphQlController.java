package de.fhdo.PlanTogether.controllers.graphql;

import de.fhdo.PlanTogether.dto.eventparticipant.EventParticipantDto;
import de.fhdo.PlanTogether.dto.event.EventDto;
import de.fhdo.PlanTogether.dto.user.UserDto;

import de.fhdo.PlanTogether.services.eventparticipant.EventParticipantService;
import de.fhdo.PlanTogether.services.event.EventService;
import de.fhdo.PlanTogether.services.user.UserService;

import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

import java.util.List;
import java.util.UUID;

@Controller
public class EventParticipantGraphQlController {

    private final EventParticipantService participantService;
    private final EventService eventService;
    private final UserService userService;

    public EventParticipantGraphQlController(
            EventParticipantService participantService,
            EventService eventService,
            UserService userService) {

        this.participantService = participantService;
        this.eventService = eventService;
        this.userService = userService;
    }

    // QUERIES

    @QueryMapping
    public List<EventParticipantDto> getParticipants(
            @Argument UUID eventId) {

        return participantService
                .getParticipantsByEvent(eventId);
    }

    @QueryMapping
    public List<EventParticipantDto> getUserInvitations(
            @Argument UUID userId) {

        return participantService
                .getInvitationsByUser(userId);
    }

    // MUTATIONS

    @MutationMapping
    public EventParticipantDto inviteParticipant(
            @Argument UUID eventId,
            @Argument UUID userId) {

        return participantService
                .inviteParticipant(eventId, userId);
    }

    @MutationMapping
    public EventParticipantDto acceptInvitation(
            @Argument UUID eventId,
            @Argument UUID userId) {

        return participantService
                .acceptInvitation(eventId, userId);
    }

    @MutationMapping
    public EventParticipantDto declineInvitation(
            @Argument UUID eventId,
            @Argument UUID userId) {

        return participantService
                .declineInvitation(eventId, userId);
    }

    // RELATIONSHIP RESOLVERS

    @SchemaMapping(
        typeName = "EventParticipant",
        field = "event"
    )
    public EventDto participantEvent(
            EventParticipantDto participant) {

        return eventService.getEvent(
                participant.getEventId());
    }

    @SchemaMapping(
        typeName = "EventParticipant",
        field = "user"
    )
    public UserDto participantUser(
            EventParticipantDto participant) {

        return userService.getUser(
                participant.getUserId());
    }

    @SchemaMapping(
        typeName = "Event",
        field = "participants"
    )
    public List<EventParticipantDto> eventParticipants(
            EventDto event) {

        return participantService
                .getParticipantsByEvent(event.getId());
    }

    @SchemaMapping(
        typeName = "User",
        field = "eventInvitations"
    )
    public List<EventParticipantDto> userInvitations(
            UserDto user) {

        return participantService
                .getInvitationsByUser(user.getId());
    }
}