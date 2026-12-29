package de.fhdo.PlanTogether.controllers.graphql;

import de.fhdo.PlanTogether.dto.event.CreateEventRequest;
import de.fhdo.PlanTogether.dto.event.EventDto;
import de.fhdo.PlanTogether.dto.event.UpdateEventRequest;
import de.fhdo.PlanTogether.services.event.EventService;

import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.util.List;
import java.util.UUID;

@Controller
public class EventGraphQlController {

    private final EventService eventService;

    // Constructor injection
    public EventGraphQlController(EventService eventService) {
        this.eventService = eventService;
    }

    // 1. Retrieve an individual event by its ID
    @QueryMapping
    public EventDto getEvent(
            @Argument("eventId") UUID eventId) {

        return eventService.getEvent(eventId);
    }

    // 2. Retrieve all events or filter upcoming active events
    @QueryMapping
    public List<EventDto> getEvents(
            @Argument("upcoming") boolean upcoming) {

        if (upcoming) {
            return eventService.getUpcomingEvents();
        }

        return eventService.getAllEvents();
    }

    // 3. Create an event belonging to an existing group
    @MutationMapping
    public EventDto createEvent(
            @Argument("groupId") UUID groupId,
            @Argument("input") CreateEventRequest input) {

        return eventService.createEvent(
                groupId,
                input.title(),
                input.description(),
                input.location(),
                input.startDate(),
                input.endDate());
    }

    // 4. Fully update an existing event
    @MutationMapping
    public EventDto updateEvent(
            @Argument("eventId") UUID eventId,
            @Argument("input") UpdateEventRequest input) {

        return eventService.updateEvent(
                eventId,
                input.title(),
                input.description(),
                input.location(),
                input.startDate(),
                input.endDate());
    }

    // 5. Cancel an existing event
    @MutationMapping
    public EventDto cancelEvent(
            @Argument("eventId") UUID eventId) {

        return eventService.cancelEvent(eventId);
    }
}