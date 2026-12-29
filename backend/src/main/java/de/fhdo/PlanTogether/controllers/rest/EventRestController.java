package de.fhdo.PlanTogether.controllers.rest;

import de.fhdo.PlanTogether.dto.event.CreateEventRequest;
import de.fhdo.PlanTogether.dto.event.EventDto;
import de.fhdo.PlanTogether.dto.event.UpdateEventRequest;
import de.fhdo.PlanTogether.services.event.EventService;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(value = "/api", produces = {
        MediaType.APPLICATION_JSON_VALUE,
        MediaType.APPLICATION_XML_VALUE
})
public class EventRestController {

    private final EventService eventService;

    // Constructor injection
    public EventRestController(EventService eventService) {
        this.eventService = eventService;
    }

    // 1. Retrieve all events or filter upcoming events
    @GetMapping("/events")
    public List<EventDto> getEvents(
            @RequestParam(name = "upcoming", defaultValue = "false") boolean upcoming) {

        if (upcoming) {
            return eventService.getUpcomingEvents();
        }

        return eventService.getAllEvents();
    }

    // 2. Retrieve a single event
    @GetMapping("/events/{eventId}")
    public EventDto getEvent(
            @PathVariable("eventId") UUID eventId) {

        return eventService.getEvent(eventId);
    }

    // 3. Retrieve events belonging to a group
    @GetMapping("/groups/{groupId}/events")
    public List<EventDto> getEventsByGroup(
            @PathVariable("groupId") UUID groupId) {

        return eventService.getEventsByGroup(groupId);
    }

    // 4. Create an event belonging to a group
    @PostMapping(value = "/groups/{groupId}/events", consumes = {
            MediaType.APPLICATION_JSON_VALUE,
            MediaType.APPLICATION_XML_VALUE
    })
    public ResponseEntity<EventDto> createEvent(
            @PathVariable("groupId") UUID groupId,
            @RequestBody CreateEventRequest request) {

        EventDto createdEvent = eventService.createEvent(
                groupId,
                request.title(),
                request.description(),
                request.location(),
                request.startDate(),
                request.endDate());

        URI location = URI.create(
                "/api/events/" + createdEvent.getId());

        return ResponseEntity
                .created(location)
                .body(createdEvent);
    }

    // 5. Update an existing event
    @PutMapping(value = "/events/{eventId}", consumes = {
            MediaType.APPLICATION_JSON_VALUE,
            MediaType.APPLICATION_XML_VALUE
    })
    public ResponseEntity<EventDto> updateEvent(
            @PathVariable("eventId") UUID eventId,
            @RequestBody UpdateEventRequest request) {

        EventDto updatedEvent = eventService.updateEvent(
                eventId,
                request.title(),
                request.description(),
                request.location(),
                request.startDate(),
                request.endDate());

        return ResponseEntity.ok(updatedEvent);
    }

    // 6. Cancel an existing event
    @PostMapping("/events/{eventId}/cancel")
    public ResponseEntity<EventDto> cancelEvent(
            @PathVariable("eventId") UUID eventId) {

        EventDto cancelledEvent = eventService.cancelEvent(eventId);

        return ResponseEntity.ok(cancelledEvent);
    }
}