package de.fhdo.PlanTogether.controller.rest;

import de.fhdo.PlanTogether.controllers.rest.EventRestController;
import de.fhdo.PlanTogether.dto.event.EventDto;
import de.fhdo.PlanTogether.entities.event.EventStatus;
import de.fhdo.PlanTogether.exceptions.ResourceNotFoundException;
import de.fhdo.PlanTogether.services.event.EventService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@WebMvcTest(EventRestController.class)
class EventRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EventService eventService;

    // 1. Retrieve an existing event as JSON
    @Test
    void shouldReturnExistingEventAsJson() throws Exception {

        // Arrange
        UUID eventId = UUID.randomUUID();

        EventDto event = createTestEvent(
                eventId, "Project Meeting");

        event.setDescription("Discuss the project");

        when(eventService.getEvent(eventId))
                .thenReturn(event);

        // Act and Assert
        mockMvc.perform(get("/api/events/{eventId}", eventId)
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id")
                        .value(eventId.toString()))
                .andExpect(jsonPath("$.title")
                        .value("Project Meeting"))
                .andExpect(jsonPath("$.description")
                        .value("Discuss the project"))
                .andExpect(jsonPath("$.location")
                        .value("University"))
                .andExpect(jsonPath("$.status")
                        .value("ACTIVE"));

        verify(eventService).getEvent(eventId);
    }

    // 2. Retrieve an existing event as XML
    @Test
    void shouldReturnExistingEventAsXml() throws Exception {

        // Arrange
        UUID eventId = UUID.randomUUID();

        EventDto event = createTestEvent(
                eventId, "Movie Night");

        when(eventService.getEvent(eventId))
                .thenReturn(event);

        // Act and Assert
        mockMvc.perform(get("/api/events/{eventId}", eventId)
                .accept(MediaType.APPLICATION_XML))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_XML))
                .andExpect(xpath("/EventDto/id")
                        .string(eventId.toString()))
                .andExpect(xpath("/EventDto/title")
                        .string("Movie Night"))
                .andExpect(xpath("/EventDto/location")
                        .string("University"))
                .andExpect(xpath("/EventDto/status")
                        .string("ACTIVE"));

        verify(eventService).getEvent(eventId);
    }

    // 3. Retrieve all events
    @Test
    void shouldReturnAllEvents() throws Exception {

        // Arrange
        EventDto firstEvent = createTestEvent(
                UUID.randomUUID(), "Movie Night");

        EventDto secondEvent = createTestEvent(
                UUID.randomUUID(), "Project Meeting");

        when(eventService.getAllEvents())
                .thenReturn(List.of(firstEvent, secondEvent));

        // Act and Assert
        mockMvc.perform(get("/api/events")
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].title")
                        .value("Movie Night"))
                .andExpect(jsonPath("$[1].title")
                        .value("Project Meeting"));

        verify(eventService).getAllEvents();
        verify(eventService, never()).getUpcomingEvents();
    }

    // 4. Retrieve upcoming events
    @Test
    void shouldReturnUpcomingEvents() throws Exception {

        // Arrange
        EventDto event = createTestEvent(
                UUID.randomUUID(), "Future Meeting");

        LocalDateTime start = LocalDateTime.now().plusDays(7);

        event.setStartDate(start);
        event.setEndDate(start.plusHours(2));

        when(eventService.getUpcomingEvents())
                .thenReturn(List.of(event));

        // Act and Assert
        mockMvc.perform(get("/api/events")
                .param("upcoming", "true")
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title")
                        .value("Future Meeting"))
                .andExpect(jsonPath("$[0].status")
                        .value("ACTIVE"))
                .andExpect(jsonPath("$[0].startDate").exists());

        verify(eventService).getUpcomingEvents();
        verify(eventService, never()).getAllEvents();
    }

    // 5. Explicitly disable the upcoming filter
    @Test
    void shouldReturnAllEventsWhenUpcomingIsFalse() throws Exception {

        // Arrange
        EventDto event = createTestEvent(
                UUID.randomUUID(), "Study Session");

        when(eventService.getAllEvents())
                .thenReturn(List.of(event));

        // Act and Assert
        mockMvc.perform(get("/api/events")
                .param("upcoming", "false")
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title")
                        .value("Study Session"));

        verify(eventService).getAllEvents();
        verify(eventService, never()).getUpcomingEvents();
    }

    // 6. Retrieve events belonging to a group
    @Test
    void shouldReturnEventsByGroup() throws Exception {

        // Arrange
        UUID groupId = UUID.randomUUID();

        EventDto event = createTestEvent(
                UUID.randomUUID(), "Group Meeting");

        event.setGroupId(groupId);

        when(eventService.getEventsByGroup(groupId))
                .thenReturn(List.of(event));

        // Act and Assert
        mockMvc.perform(get("/api/groups/{groupId}/events", groupId)
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title")
                        .value("Group Meeting"))
                .andExpect(jsonPath("$[0].groupId")
                        .value(groupId.toString()));

        verify(eventService).getEventsByGroup(groupId);
        verify(eventService, never()).getAllEvents();
    }

    // 7. Retrieve an empty event collection
    @Test
    void shouldReturnEmptyEventList() throws Exception {

        // Arrange
        when(eventService.getAllEvents())
                .thenReturn(List.of());

        // Act and Assert
        mockMvc.perform(get("/api/events")
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());

        verify(eventService).getAllEvents();
    }

    // 8. Retrieve a nonexistent event
    @Test
    void shouldReturnNotFoundForMissingEvent() throws Exception {

        // Arrange
        UUID eventId = UUID.randomUUID();

        when(eventService.getEvent(eventId))
                .thenThrow(new ResourceNotFoundException(
                        "Event", eventId));

        // Act and Assert
        mockMvc.perform(get("/api/events/{eventId}", eventId)
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Not Found"))
                .andExpect(jsonPath("$.detail")
                        .value("Event not found: " + eventId));

        verify(eventService).getEvent(eventId);
    }

    // 9. Reject an invalid event UUID
    @Test
    void shouldRejectInvalidEventId() throws Exception {

        // Act and Assert
        mockMvc.perform(get("/api/events/abc")
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(eventService);
    }

    // 10. Reject an invalid upcoming parameter
    @Test
    void shouldRejectInvalidUpcomingParameter() throws Exception {

        // Act and Assert
        mockMvc.perform(get("/api/events")
                .param("upcoming", "banana")
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(eventService);
    }

    // 11. Reject an unsupported response format
    @Test
    void shouldRejectUnsupportedResponseFormat() throws Exception {

        // Act and Assert
        mockMvc.perform(get("/api/events")
                .accept(MediaType.TEXT_PLAIN))
                .andExpect(status().isNotAcceptable());

        verifyNoInteractions(eventService);
    }

    // 12. Retrieve events of a nonexistent group
    @Test
    void shouldReturnNotFoundForMissingGroup() throws Exception {

        // Arrange
        UUID groupId = UUID.randomUUID();

        when(eventService.getEventsByGroup(groupId))
                .thenThrow(new ResourceNotFoundException(
                        "Group", groupId));

        // Act and Assert
        mockMvc.perform(get("/api/groups/{groupId}/events", groupId)
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Not Found"))
                .andExpect(jsonPath("$.detail")
                        .value("Group not found: " + groupId));

        verify(eventService).getEventsByGroup(groupId);
    }

    // 13. Reject an invalid group UUID
    @Test
    void shouldRejectInvalidGroupId() throws Exception {

        // Act and Assert
        mockMvc.perform(get("/api/groups/abc/events")
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(eventService);
    }

    // Helper: Create an event DTO for testing
    private EventDto createTestEvent(UUID eventId, String title) {

        EventDto event = new EventDto();

        event.setId(eventId);
        event.setTitle(title);
        event.setDescription("Test description");
        event.setLocation("University");
        event.setGroupId(UUID.randomUUID());
        event.setStatus(EventStatus.ACTIVE);

        return event;
    }

    // ============================================================
    // EVENT CREATION - POST /api/groups/{groupId}/events
    // ============================================================

    // 14. Create an event using JSON
    @Test
    void shouldCreateEventUsingJson() throws Exception {

        // Arrange
        UUID groupId = UUID.randomUUID();
        UUID eventId = UUID.randomUUID();

        LocalDateTime start = LocalDateTime.of(2027, 5, 10, 10, 0);

        LocalDateTime end = LocalDateTime.of(2027, 5, 10, 12, 0);

        EventDto event = createTestEvent(
                eventId, "Project Meeting");

        event.setGroupId(groupId);
        event.setDescription("Discuss the project");
        event.setStartDate(start);
        event.setEndDate(end);

        when(eventService.createEvent(
                groupId,
                "Project Meeting",
                "Discuss the project",
                "University",
                start,
                end))
                .thenReturn(event);

        String requestBody = """
                {
                    "title": "Project Meeting",
                    "description": "Discuss the project",
                    "location": "University",
                    "startDate": "2027-05-10T10:00:00",
                    "endDate": "2027-05-10T12:00:00"
                }
                """;

        // Act and Assert
        mockMvc.perform(post("/api/groups/{groupId}/events", groupId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location", "/api/events/" + eventId))
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id")
                        .value(eventId.toString()))
                .andExpect(jsonPath("$.groupId")
                        .value(groupId.toString()))
                .andExpect(jsonPath("$.title")
                        .value("Project Meeting"))
                .andExpect(jsonPath("$.description")
                        .value("Discuss the project"))
                .andExpect(jsonPath("$.location")
                        .value("University"))
                .andExpect(jsonPath("$.startDate")
                        .value("2027-05-10T10:00:00"))
                .andExpect(jsonPath("$.endDate")
                        .value("2027-05-10T12:00:00"))
                .andExpect(jsonPath("$.status")
                        .value("ACTIVE"));

        verify(eventService).createEvent(
                groupId,
                "Project Meeting",
                "Discuss the project",
                "University",
                start,
                end);
    }

    // 15. Create an event using XML
    @Test
    void shouldCreateEventUsingXml() throws Exception {

        // Arrange
        UUID groupId = UUID.randomUUID();
        UUID eventId = UUID.randomUUID();

        LocalDateTime start = LocalDateTime.of(2027, 5, 10, 10, 0);

        LocalDateTime end = LocalDateTime.of(2027, 5, 10, 12, 0);

        EventDto event = createTestEvent(
                eventId, "XML Meeting");

        event.setGroupId(groupId);
        event.setDescription("Testing XML");
        event.setStartDate(start);
        event.setEndDate(end);

        when(eventService.createEvent(
                groupId,
                "XML Meeting",
                "Testing XML",
                "University",
                start,
                end))
                .thenReturn(event);

        String requestBody = """
                <CreateEventRequest>
                    <title>XML Meeting</title>
                    <description>Testing XML</description>
                    <location>University</location>
                    <startDate>2027-05-10T10:00:00</startDate>
                    <endDate>2027-05-10T12:00:00</endDate>
                </CreateEventRequest>
                """;

        // Act and Assert
        mockMvc.perform(post("/api/groups/{groupId}/events", groupId)
                .contentType(MediaType.APPLICATION_XML)
                .accept(MediaType.APPLICATION_XML)
                .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location", "/api/events/" + eventId))
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_XML))
                .andExpect(xpath("/EventDto/id")
                        .string(eventId.toString()))
                .andExpect(xpath("/EventDto/groupId")
                        .string(groupId.toString()))
                .andExpect(xpath("/EventDto/title")
                        .string("XML Meeting"))
                .andExpect(xpath("/EventDto/location")
                        .string("University"))
                .andExpect(xpath("/EventDto/status")
                        .string("ACTIVE"));

        verify(eventService).createEvent(
                groupId,
                "XML Meeting",
                "Testing XML",
                "University",
                start,
                end);
    }

    // 16. Create an event without dates
    @Test
    void shouldCreateEventWithoutDates() throws Exception {

        // Arrange
        UUID groupId = UUID.randomUUID();
        UUID eventId = UUID.randomUUID();

        EventDto event = createTestEvent(
                eventId, "Group Trip");

        event.setGroupId(groupId);
        event.setDescription("Choose a date later");
        event.setLocation("Dortmund");

        when(eventService.createEvent(
                groupId,
                "Group Trip",
                "Choose a date later",
                "Dortmund",
                null,
                null))
                .thenReturn(event);

        String requestBody = """
                {
                    "title": "Group Trip",
                    "description": "Choose a date later",
                    "location": "Dortmund",
                    "startDate": null,
                    "endDate": null
                }
                """;

        // Act and Assert
        mockMvc.perform(post("/api/groups/{groupId}/events", groupId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location", "/api/events/" + eventId))
                .andExpect(jsonPath("$.title")
                        .value("Group Trip"))
                .andExpect(jsonPath("$.startDate").isEmpty())
                .andExpect(jsonPath("$.endDate").isEmpty())
                .andExpect(jsonPath("$.status")
                        .value("ACTIVE"));

        verify(eventService).createEvent(
                groupId,
                "Group Trip",
                "Choose a date later",
                "Dortmund",
                null,
                null);
    }

    // 17. Create an event with only the required information
    @Test
    void shouldCreateEventWithOnlyTitle() throws Exception {

        // Arrange
        UUID groupId = UUID.randomUUID();
        UUID eventId = UUID.randomUUID();

        EventDto event = createTestEvent(
                eventId, "Planning Meeting");

        event.setGroupId(groupId);
        event.setDescription(null);
        event.setLocation(null);

        when(eventService.createEvent(
                groupId,
                "Planning Meeting",
                null,
                null,
                null,
                null))
                .thenReturn(event);

        String requestBody = """
                {
                    "title": "Planning Meeting"
                }
                """;

        // Act and Assert
        mockMvc.perform(post("/api/groups/{groupId}/events", groupId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title")
                        .value("Planning Meeting"))
                .andExpect(jsonPath("$.description").isEmpty())
                .andExpect(jsonPath("$.location").isEmpty())
                .andExpect(jsonPath("$.status")
                        .value("ACTIVE"));

        verify(eventService).createEvent(
                groupId,
                "Planning Meeting",
                null,
                null,
                null,
                null);
    }

    // 18. Reject an empty event title
    @Test
    void shouldRejectCreatingEventWithEmptyTitle() throws Exception {

        // Arrange
        UUID groupId = UUID.randomUUID();

        when(eventService.createEvent(
                groupId, "", "Description",
                "University", null, null))
                .thenThrow(new IllegalArgumentException(
                        "Event title cannot be empty"));

        String requestBody = """
                {
                    "title": "",
                    "description": "Description",
                    "location": "University"
                }
                """;

        // Act and Assert
        mockMvc.perform(post("/api/groups/{groupId}/events", groupId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail")
                        .value("Event title cannot be empty"));

        verify(eventService).createEvent(
                groupId, "", "Description",
                "University", null, null);
    }

    // 19. Reject invalid event dates
    @Test
    void shouldRejectCreatingEventWithInvalidDates() throws Exception {

        // Arrange
        UUID groupId = UUID.randomUUID();

        LocalDateTime start = LocalDateTime.of(2027, 5, 10, 15, 0);

        LocalDateTime end = LocalDateTime.of(2027, 5, 10, 10, 0);

        when(eventService.createEvent(
                groupId, "Meeting", null,
                null, start, end))
                .thenThrow(new IllegalArgumentException(
                        "End date must be after start date"));

        String requestBody = """
                {
                    "title": "Meeting",
                    "startDate": "2027-05-10T15:00:00",
                    "endDate": "2027-05-10T10:00:00"
                }
                """;

        // Act and Assert
        mockMvc.perform(post("/api/groups/{groupId}/events", groupId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail")
                        .value("End date must be after start date"));

        verify(eventService).createEvent(
                groupId, "Meeting", null,
                null, start, end);
    }

    // 20. Reject incomplete event dates
    @Test
    void shouldRejectCreatingEventWithIncompleteDates() throws Exception {

        // Arrange
        UUID groupId = UUID.randomUUID();

        LocalDateTime start = LocalDateTime.of(2027, 5, 10, 10, 0);

        when(eventService.createEvent(
                groupId, "Meeting", null,
                null, start, null))
                .thenThrow(new IllegalArgumentException(
                        "Both start and end dates must be provided"));

        String requestBody = """
                {
                    "title": "Meeting",
                    "startDate": "2027-05-10T10:00:00"
                }
                """;

        // Act and Assert
        mockMvc.perform(post("/api/groups/{groupId}/events", groupId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail")
                        .value("Both start and end dates must be provided"));

        verify(eventService).createEvent(
                groupId, "Meeting", null,
                null, start, null);
    }

    // 21. Reject a description exceeding 2000 characters
    @Test
    void shouldRejectCreatingEventWithTooLongDescription()
            throws Exception {

        // Arrange
        UUID groupId = UUID.randomUUID();

        String description = "a".repeat(2001);

        when(eventService.createEvent(
                groupId, "Meeting", description,
                null, null, null))
                .thenThrow(new IllegalArgumentException(
                        "Event description must not exceed 2000 characters"));

        String requestBody = """
                {
                    "title": "Meeting",
                    "description": "%s"
                }
                """.formatted(description);

        // Act and Assert
        mockMvc.perform(post("/api/groups/{groupId}/events", groupId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail")
                        .value("Event description must not exceed 2000 characters"));

        verify(eventService).createEvent(
                groupId, "Meeting", description,
                null, null, null);
    }

    // 22. Reject a location exceeding 255 characters
    @Test
    void shouldRejectCreatingEventWithTooLongLocation()
            throws Exception {

        // Arrange
        UUID groupId = UUID.randomUUID();

        String location = "a".repeat(256);

        when(eventService.createEvent(
                groupId, "Meeting", null,
                location, null, null))
                .thenThrow(new IllegalArgumentException(
                        "Event location must not exceed 255 characters"));

        String requestBody = """
                {
                    "title": "Meeting",
                    "location": "%s"
                }
                """.formatted(location);

        // Act and Assert
        mockMvc.perform(post("/api/groups/{groupId}/events", groupId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail")
                        .value("Event location must not exceed 255 characters"));

        verify(eventService).createEvent(
                groupId, "Meeting", null,
                location, null, null);
    }

    // 23. Reject event creation for a nonexistent group
    @Test
    void shouldRejectCreatingEventForMissingGroup() throws Exception {

        // Arrange
        UUID groupId = UUID.randomUUID();

        when(eventService.createEvent(
                groupId, "Meeting", null,
                null, null, null))
                .thenThrow(new ResourceNotFoundException(
                        "Group", groupId));

        String requestBody = """
                {
                    "title": "Meeting"
                }
                """;

        // Act and Assert
        mockMvc.perform(post("/api/groups/{groupId}/events", groupId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail")
                        .value("Group not found: " + groupId));

        verify(eventService).createEvent(
                groupId, "Meeting", null,
                null, null, null);
    }

    // 24. Reject an invalid group UUID
    @Test
    void shouldRejectCreatingEventWithInvalidGroupId()
            throws Exception {

        // Arrange
        String requestBody = """
                {
                    "title": "Meeting"
                }
                """;

        // Act and Assert
        mockMvc.perform(post("/api/groups/abc/events")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(eventService);
    }

    // 25. Reject a missing request body
    @Test
    void shouldRejectCreatingEventWithoutRequestBody()
            throws Exception {

        // Arrange
        UUID groupId = UUID.randomUUID();

        // Act and Assert
        mockMvc.perform(post("/api/groups/{groupId}/events", groupId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(eventService);
    }

    // 26. Reject malformed JSON
    @Test
    void shouldRejectCreatingEventWithMalformedJson()
            throws Exception {

        // Arrange
        UUID groupId = UUID.randomUUID();

        String malformedJson = """
                {
                    "title": "Invalid JSON"
                """;

        // Act and Assert
        mockMvc.perform(post("/api/groups/{groupId}/events", groupId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(malformedJson))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(eventService);
    }

    // 27. Reject an unsupported request format
    @Test
    void shouldRejectCreatingEventWithUnsupportedContentType()
            throws Exception {

        // Arrange
        UUID groupId = UUID.randomUUID();

        // Act and Assert
        mockMvc.perform(post("/api/groups/{groupId}/events", groupId)
                .contentType(MediaType.TEXT_PLAIN)
                .accept(MediaType.APPLICATION_JSON)
                .content("Project Meeting"))
                .andExpect(status().isUnsupportedMediaType());

        verifyNoInteractions(eventService);
    }

    // 28. Reject an unsupported response format
    @Test
    void shouldRejectCreatingEventWithUnsupportedAcceptHeader()
            throws Exception {

        // Arrange
        UUID groupId = UUID.randomUUID();

        String requestBody = """
                {
                    "title": "Meeting"
                }
                """;

        // Act and Assert
        mockMvc.perform(post("/api/groups/{groupId}/events", groupId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.TEXT_PLAIN)
                .content(requestBody))
                .andExpect(status().isNotAcceptable());

        verifyNoInteractions(eventService);
    }

    // 29. Accept JSON and return XML
    @Test
    void shouldCreateEventUsingJsonAndReturnXml()
            throws Exception {

        // Arrange
        UUID groupId = UUID.randomUUID();
        UUID eventId = UUID.randomUUID();

        EventDto event = createTestEvent(
                eventId, "JSON to XML");

        event.setGroupId(groupId);
        event.setDescription(null);
        event.setLocation(null);

        when(eventService.createEvent(
                groupId, "JSON to XML", null,
                null, null, null))
                .thenReturn(event);

        String requestBody = """
                {
                    "title": "JSON to XML"
                }
                """;

        // Act and Assert
        mockMvc.perform(post("/api/groups/{groupId}/events", groupId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_XML)
                .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_XML))
                .andExpect(header().string(
                        "Location", "/api/events/" + eventId))
                .andExpect(xpath("/EventDto/title")
                        .string("JSON to XML"))
                .andExpect(xpath("/EventDto/status")
                        .string("ACTIVE"));

        verify(eventService).createEvent(
                groupId, "JSON to XML", null,
                null, null, null);
    }

    // 30. Accept XML and return JSON
    @Test
    void shouldCreateEventUsingXmlAndReturnJson()
            throws Exception {

        // Arrange
        UUID groupId = UUID.randomUUID();
        UUID eventId = UUID.randomUUID();

        EventDto event = createTestEvent(
                eventId, "XML to JSON");

        event.setGroupId(groupId);
        event.setDescription(null);
        event.setLocation(null);

        when(eventService.createEvent(
                groupId, "XML to JSON", null,
                null, null, null))
                .thenReturn(event);

        String requestBody = """
                <CreateEventRequest>
                    <title>XML to JSON</title>
                </CreateEventRequest>
                """;

        // Act and Assert
        mockMvc.perform(post("/api/groups/{groupId}/events", groupId)
                .contentType(MediaType.APPLICATION_XML)
                .accept(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(header().string(
                        "Location", "/api/events/" + eventId))
                .andExpect(jsonPath("$.title")
                        .value("XML to JSON"))
                .andExpect(jsonPath("$.status")
                        .value("ACTIVE"));

        verify(eventService).createEvent(
                groupId, "XML to JSON", null,
                null, null, null);
    }
}