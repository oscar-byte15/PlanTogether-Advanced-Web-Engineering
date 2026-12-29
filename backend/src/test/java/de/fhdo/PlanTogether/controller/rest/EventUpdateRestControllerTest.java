package de.fhdo.PlanTogether.controller.rest;

import de.fhdo.PlanTogether.controllers.rest.EventRestController;
import de.fhdo.PlanTogether.dto.event.EventDto;
import de.fhdo.PlanTogether.entities.event.EventStatus;
import de.fhdo.PlanTogether.exceptions.ResourceNotFoundException;
import de.fhdo.PlanTogether.services.event.EventService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(EventRestController.class)
class EventUpdateRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EventService eventService;

    private UUID eventId;
    private UUID groupId;

    private LocalDateTime start;
    private LocalDateTime end;

    private EventDto updatedEvent;

    private static final String EVENT_URL = "/api/events/{eventId}";

    private static final String VALID_JSON = """
            {
                "title": "Updated Meeting",
                "description": "Updated description",
                "location": "University Library",
                "startDate": "2027-05-10T10:00:00",
                "endDate": "2027-05-10T12:00:00"
            }
            """;

    private static final String VALID_XML = """
            <UpdateEventRequest>
                <title>Updated Meeting</title>
                <description>Updated description</description>
                <location>University Library</location>
                <startDate>2027-05-10T10:00:00</startDate>
                <endDate>2027-05-10T12:00:00</endDate>
            </UpdateEventRequest>
            """;

    // Shared test data
    @BeforeEach
    void setUp() {

        eventId = UUID.randomUUID();
        groupId = UUID.randomUUID();

        start = LocalDateTime.of(
                2027, 5, 10, 10, 0);

        end = LocalDateTime.of(
                2027, 5, 10, 12, 0);

        updatedEvent = new EventDto();

        updatedEvent.setId(eventId);
        updatedEvent.setGroupId(groupId);
        updatedEvent.setTitle("Updated Meeting");
        updatedEvent.setDescription("Updated description");
        updatedEvent.setLocation("University Library");
        updatedEvent.setStartDate(start);
        updatedEvent.setEndDate(end);
        updatedEvent.setStatus(EventStatus.ACTIVE);
    }

    // 1. Update an event using JSON
    @Test
    void shouldUpdateEventUsingJson() throws Exception {

        // Arrange
        mockSuccessfulUpdate();

        // Act and Assert
        mockMvc.perform(put(EVENT_URL, eventId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(VALID_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id")
                        .value(eventId.toString()))
                .andExpect(jsonPath("$.groupId")
                        .value(groupId.toString()))
                .andExpect(jsonPath("$.title")
                        .value("Updated Meeting"))
                .andExpect(jsonPath("$.description")
                        .value("Updated description"))
                .andExpect(jsonPath("$.location")
                        .value("University Library"))
                .andExpect(jsonPath("$.startDate")
                        .value("2027-05-10T10:00:00"))
                .andExpect(jsonPath("$.endDate")
                        .value("2027-05-10T12:00:00"))
                .andExpect(jsonPath("$.status")
                        .value("ACTIVE"));

        verifySuccessfulUpdate();
    }

    // 2. Update an event using XML
    @Test
    void shouldUpdateEventUsingXml() throws Exception {

        // Arrange
        mockSuccessfulUpdate();

        // Act and Assert
        mockMvc.perform(put(EVENT_URL, eventId)
                .contentType(MediaType.APPLICATION_XML)
                .accept(MediaType.APPLICATION_XML)
                .content(VALID_XML))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_XML))
                .andExpect(xpath("/EventDto/id")
                        .string(eventId.toString()))
                .andExpect(xpath("/EventDto/groupId")
                        .string(groupId.toString()))
                .andExpect(xpath("/EventDto/title")
                        .string("Updated Meeting"))
                .andExpect(xpath("/EventDto/description")
                        .string("Updated description"))
                .andExpect(xpath("/EventDto/location")
                        .string("University Library"))
                .andExpect(xpath("/EventDto/status")
                        .string("ACTIVE"));

        verifySuccessfulUpdate();
    }

    // 3. Accept JSON and return XML
    @Test
    void shouldUpdateEventUsingJsonAndReturnXml()
            throws Exception {

        // Arrange
        mockSuccessfulUpdate();

        // Act and Assert
        mockMvc.perform(put(EVENT_URL, eventId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_XML)
                .content(VALID_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_XML))
                .andExpect(xpath("/EventDto/id")
                        .string(eventId.toString()))
                .andExpect(xpath("/EventDto/title")
                        .string("Updated Meeting"))
                .andExpect(xpath("/EventDto/status")
                        .string("ACTIVE"));

        verifySuccessfulUpdate();
    }

    // 4. Accept XML and return JSON
    @Test
    void shouldUpdateEventUsingXmlAndReturnJson()
            throws Exception {

        // Arrange
        mockSuccessfulUpdate();

        // Act and Assert
        mockMvc.perform(put(EVENT_URL, eventId)
                .contentType(MediaType.APPLICATION_XML)
                .accept(MediaType.APPLICATION_JSON)
                .content(VALID_XML))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id")
                        .value(eventId.toString()))
                .andExpect(jsonPath("$.title")
                        .value("Updated Meeting"))
                .andExpect(jsonPath("$.status")
                        .value("ACTIVE"));

        verifySuccessfulUpdate();
    }

    // 5. Update an event without dates
    @Test
    void shouldUpdateEventWithoutDates() throws Exception {

        // Arrange
        updatedEvent.setStartDate(null);
        updatedEvent.setEndDate(null);

        when(eventService.updateEvent(
                eventId,
                "Updated Meeting",
                "Updated description",
                "University Library",
                null,
                null))
                .thenReturn(updatedEvent);

        String requestBody = """
                {
                    "title": "Updated Meeting",
                    "description": "Updated description",
                    "location": "University Library",
                    "startDate": null,
                    "endDate": null
                }
                """;

        // Act and Assert
        mockMvc.perform(put(EVENT_URL, eventId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startDate").isEmpty())
                .andExpect(jsonPath("$.endDate").isEmpty())
                .andExpect(jsonPath("$.status")
                        .value("ACTIVE"));

        verify(eventService).updateEvent(
                eventId,
                "Updated Meeting",
                "Updated description",
                "University Library",
                null,
                null);
    }

    // 6. Remove optional event information
    @Test
    void shouldUpdateEventWithOnlyTitle() throws Exception {

        // Arrange
        updatedEvent.setDescription(null);
        updatedEvent.setLocation(null);
        updatedEvent.setStartDate(null);
        updatedEvent.setEndDate(null);

        when(eventService.updateEvent(
                eventId,
                "Updated Meeting",
                null,
                null,
                null,
                null))
                .thenReturn(updatedEvent);

        String requestBody = """
                {
                    "title": "Updated Meeting"
                }
                """;

        // Act and Assert
        mockMvc.perform(put(EVENT_URL, eventId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title")
                        .value("Updated Meeting"))
                .andExpect(jsonPath("$.description").isEmpty())
                .andExpect(jsonPath("$.location").isEmpty())
                .andExpect(jsonPath("$.startDate").isEmpty())
                .andExpect(jsonPath("$.endDate").isEmpty())
                .andExpect(jsonPath("$.status")
                        .value("ACTIVE"));

        verify(eventService).updateEvent(
                eventId,
                "Updated Meeting",
                null,
                null,
                null,
                null);
    }

    // 7. Repeat an identical PUT request
    @Test
    void shouldHandleRepeatedIdenticalUpdates()
            throws Exception {

        // Arrange
        mockSuccessfulUpdate();

        // Act and Assert
        for (int i = 0; i < 2; i++) {

            mockMvc.perform(put(EVENT_URL, eventId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .content(VALID_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id")
                            .value(eventId.toString()))
                    .andExpect(jsonPath("$.groupId")
                            .value(groupId.toString()))
                    .andExpect(jsonPath("$.title")
                            .value("Updated Meeting"))
                    .andExpect(jsonPath("$.status")
                            .value("ACTIVE"));
        }

        verify(eventService, times(2)).updateEvent(
                eventId,
                "Updated Meeting",
                "Updated description",
                "University Library",
                start,
                end);
    }

    // 8. Reject an empty event title
    @Test
    void shouldRejectUpdatingEventWithEmptyTitle()
            throws Exception {

        // Arrange
        when(eventService.updateEvent(
                eventId, "", null,
                null, null, null))
                .thenThrow(new IllegalArgumentException(
                        "Event title cannot be empty"));

        String requestBody = """
                {
                    "title": ""
                }
                """;

        // Act and Assert
        mockMvc.perform(put(EVENT_URL, eventId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail")
                        .value("Event title cannot be empty"));

        verify(eventService).updateEvent(
                eventId, "", null,
                null, null, null);
    }

    // 9. Reject invalid event dates
    @Test
    void shouldRejectUpdatingEventWithInvalidDates()
            throws Exception {

        // Arrange
        when(eventService.updateEvent(
                eventId, "Meeting", null,
                null, end, start))
                .thenThrow(new IllegalArgumentException(
                        "End date must be after start date"));

        String requestBody = """
                {
                    "title": "Meeting",
                    "startDate": "2027-05-10T12:00:00",
                    "endDate": "2027-05-10T10:00:00"
                }
                """;

        // Act and Assert
        mockMvc.perform(put(EVENT_URL, eventId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail")
                        .value("End date must be after start date"));

        verify(eventService).updateEvent(
                eventId, "Meeting", null,
                null, end, start);
    }

    // 10. Reject incomplete dates
    @Test
    void shouldRejectUpdatingEventWithIncompleteDates()
            throws Exception {

        // Arrange
        when(eventService.updateEvent(
                eventId, "Meeting", null,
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
        mockMvc.perform(put(EVENT_URL, eventId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail")
                        .value("Both start and end dates must be provided"));

        verify(eventService).updateEvent(
                eventId, "Meeting", null,
                null, start, null);
    }

    // 11. Reject a description exceeding 2000 characters
    @Test
    void shouldRejectUpdatingEventWithTooLongDescription()
            throws Exception {

        // Arrange
        String description = "a".repeat(2001);

        when(eventService.updateEvent(
                eventId, "Meeting", description,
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
        mockMvc.perform(put(EVENT_URL, eventId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail")
                        .value("Event description must not exceed 2000 characters"));

        verify(eventService).updateEvent(
                eventId, "Meeting", description,
                null, null, null);
    }

    // 12. Reject a location exceeding 255 characters
    @Test
    void shouldRejectUpdatingEventWithTooLongLocation()
            throws Exception {

        // Arrange
        String location = "a".repeat(256);

        when(eventService.updateEvent(
                eventId, "Meeting", null,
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
        mockMvc.perform(put(EVENT_URL, eventId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail")
                        .value("Event location must not exceed 255 characters"));

        verify(eventService).updateEvent(
                eventId, "Meeting", null,
                location, null, null);
    }

    // 13. Reject updating a nonexistent event
    @Test
    void shouldRejectUpdatingMissingEvent() throws Exception {

        // Arrange
        when(eventService.updateEvent(
                eventId,
                "Updated Meeting",
                "Updated description",
                "University Library",
                start,
                end))
                .thenThrow(new ResourceNotFoundException(
                        "Event", eventId));

        // Act and Assert
        mockMvc.perform(put(EVENT_URL, eventId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(VALID_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Not Found"))
                .andExpect(jsonPath("$.detail")
                        .value("Event not found: " + eventId));

        verifySuccessfulUpdate();
    }

    // 14. Reject updating a cancelled event
    @Test
    void shouldRejectUpdatingCancelledEvent() throws Exception {

        // Arrange
        when(eventService.updateEvent(
                eventId,
                "Updated Meeting",
                "Updated description",
                "University Library",
                start,
                end))
                .thenThrow(new IllegalStateException(
                        "Cancelled events cannot be edited"));

        // Act and Assert
        mockMvc.perform(put(EVENT_URL, eventId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(VALID_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Conflict"))
                .andExpect(jsonPath("$.detail")
                        .value("Cancelled events cannot be edited"));

        verifySuccessfulUpdate();
    }

    // 15. Reject an invalid event UUID
    @Test
    void shouldRejectUpdatingEventWithInvalidId()
            throws Exception {

        // Act and Assert
        mockMvc.perform(put(EVENT_URL, "abc")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(VALID_JSON))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(eventService);
    }

    // 16. Reject a missing request body
    @Test
    void shouldRejectUpdatingEventWithoutRequestBody()
            throws Exception {

        // Act and Assert
        mockMvc.perform(put(EVENT_URL, eventId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(eventService);
    }

    // 17. Reject malformed JSON
    @Test
    void shouldRejectUpdatingEventWithMalformedJson()
            throws Exception {

        // Arrange
        String malformedJson = """
                {
                    "title": "Invalid JSON"
                """;

        // Act and Assert
        mockMvc.perform(put(EVENT_URL, eventId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(malformedJson))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(eventService);
    }

    // 18. Reject an unsupported request format
    @Test
    void shouldRejectUpdatingEventWithUnsupportedContentType()
            throws Exception {

        // Act and Assert
        mockMvc.perform(put(EVENT_URL, eventId)
                .contentType(MediaType.TEXT_PLAIN)
                .accept(MediaType.APPLICATION_JSON)
                .content("Updated Meeting"))
                .andExpect(status().isUnsupportedMediaType());

        verifyNoInteractions(eventService);
    }

    // 19. Reject an unsupported response format
    @Test
    void shouldRejectUpdatingEventWithUnsupportedAcceptHeader()
            throws Exception {

        // Act and Assert
        mockMvc.perform(put(EVENT_URL, eventId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.TEXT_PLAIN)
                .content(VALID_JSON))
                .andExpect(status().isNotAcceptable());

        verifyNoInteractions(eventService);
    }

    // Helper: Simulate a successful update
    private void mockSuccessfulUpdate() {

        when(eventService.updateEvent(
                eventId,
                "Updated Meeting",
                "Updated description",
                "University Library",
                start,
                end))
                .thenReturn(updatedEvent);
    }

    // Helper: Verify the update service invocation
    private void verifySuccessfulUpdate() {

        verify(eventService).updateEvent(
                eventId,
                "Updated Meeting",
                "Updated description",
                "University Library",
                start,
                end);
    }
}