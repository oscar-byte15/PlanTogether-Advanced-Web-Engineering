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
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(EventRestController.class)
class EventCancellationRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EventService eventService;

    private UUID eventId;
    private UUID groupId;

    private EventDto cancelledEvent;

    private static final String CANCEL_URL = "/api/events/{eventId}/cancel";

    private static final String EVENT_URL = "/api/events/{eventId}";

    private static final String ALL_EVENTS_URL = "/api/events";

    private static final String GROUP_EVENTS_URL = "/api/groups/{groupId}/events";

    // Shared test data
    @BeforeEach
    void setUp() {

        eventId = UUID.randomUUID();
        groupId = UUID.randomUUID();

        cancelledEvent = new EventDto();

        cancelledEvent.setId(eventId);
        cancelledEvent.setGroupId(groupId);
        cancelledEvent.setTitle("Project Meeting");
        cancelledEvent.setDescription("Discuss the project");
        cancelledEvent.setLocation("University Library");

        cancelledEvent.setStartDate(
                LocalDateTime.of(2027, 5, 10, 10, 0));

        cancelledEvent.setEndDate(
                LocalDateTime.of(2027, 5, 10, 12, 0));

        cancelledEvent.setStatus(EventStatus.CANCELLED);
    }

    // 1. Cancel an event and return JSON
    @Test
    void shouldCancelEventAndReturnJson() throws Exception {

        // Arrange
        mockSuccessfulCancellation();

        // Act and Assert
        mockMvc.perform(post(CANCEL_URL, eventId)
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id")
                        .value(eventId.toString()))
                .andExpect(jsonPath("$.groupId")
                        .value(groupId.toString()))
                .andExpect(jsonPath("$.title")
                        .value("Project Meeting"))
                .andExpect(jsonPath("$.status")
                        .value("CANCELLED"));

        verifyCancellationInvocation();
    }

    // 2. Cancel an event and return XML
    @Test
    void shouldCancelEventAndReturnXml() throws Exception {

        // Arrange
        mockSuccessfulCancellation();

        // Act and Assert
        mockMvc.perform(post(CANCEL_URL, eventId)
                .accept(MediaType.APPLICATION_XML))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_XML))
                .andExpect(xpath("/EventDto/id")
                        .string(eventId.toString()))
                .andExpect(xpath("/EventDto/groupId")
                        .string(groupId.toString()))
                .andExpect(xpath("/EventDto/title")
                        .string("Project Meeting"))
                .andExpect(xpath("/EventDto/status")
                        .string("CANCELLED"));

        verifyCancellationInvocation();
    }

    // 3. Cancel an event without scheduled dates
    @Test
    void shouldCancelEventWithoutDates() throws Exception {

        // Arrange
        cancelledEvent.setStartDate(null);
        cancelledEvent.setEndDate(null);

        mockSuccessfulCancellation();

        // Act and Assert
        mockMvc.perform(post(CANCEL_URL, eventId)
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(eventId.toString()))
                .andExpect(jsonPath("$.startDate").isEmpty())
                .andExpect(jsonPath("$.endDate").isEmpty())
                .andExpect(jsonPath("$.status")
                        .value("CANCELLED"));

        verifyCancellationInvocation();
    }

    // 4. Handle repeated cancellation requests
    @Test
    void shouldHandleRepeatedCancellation() throws Exception {

        // Arrange
        mockSuccessfulCancellation();

        // Act and Assert
        for (int i = 0; i < 2; i++) {

            mockMvc.perform(post(CANCEL_URL, eventId)
                    .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id")
                            .value(eventId.toString()))
                    .andExpect(jsonPath("$.groupId")
                            .value(groupId.toString()))
                    .andExpect(jsonPath("$.title")
                            .value("Project Meeting"))
                    .andExpect(jsonPath("$.status")
                            .value("CANCELLED"));
        }

        verify(eventService, times(2))
                .cancelEvent(eventId);

        verifyNoMoreInteractions(eventService);
    }

    // 5. Return the original event information after cancellation
    @Test
    void shouldReturnCancelledEventWithExistingInformation()
            throws Exception {

        // Arrange
        mockSuccessfulCancellation();

        // Act and Assert
        mockMvc.perform(post(CANCEL_URL, eventId)
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(eventId.toString()))
                .andExpect(jsonPath("$.groupId")
                        .value(groupId.toString()))
                .andExpect(jsonPath("$.title")
                        .value("Project Meeting"))
                .andExpect(jsonPath("$.description")
                        .value("Discuss the project"))
                .andExpect(jsonPath("$.location")
                        .value("University Library"))
                .andExpect(jsonPath("$.startDate")
                        .value("2027-05-10T10:00:00"))
                .andExpect(jsonPath("$.endDate")
                        .value("2027-05-10T12:00:00"))
                .andExpect(jsonPath("$.status")
                        .value("CANCELLED"));

        verifyCancellationInvocation();
    }

    // 6. Retrieve an already cancelled event
    @Test
    void shouldStillRetrieveCancelledEvent() throws Exception {

        // Arrange
        when(eventService.getEvent(eventId))
                .thenReturn(cancelledEvent);

        // Act and Assert
        mockMvc.perform(get(EVENT_URL, eventId)
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id")
                        .value(eventId.toString()))
                .andExpect(jsonPath("$.title")
                        .value("Project Meeting"))
                .andExpect(jsonPath("$.location")
                        .value("University Library"))
                .andExpect(jsonPath("$.status")
                        .value("CANCELLED"));

        verify(eventService).getEvent(eventId);
        verifyNoMoreInteractions(eventService);
    }

    // 7. Reject cancellation of a nonexistent event
    @Test
    void shouldRejectCancellationOfMissingEvent()
            throws Exception {

        // Arrange
        when(eventService.cancelEvent(eventId))
                .thenThrow(new ResourceNotFoundException(
                        "Event", eventId));

        // Act and Assert
        mockMvc.perform(post(CANCEL_URL, eventId)
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status")
                        .value(404))
                .andExpect(jsonPath("$.title")
                        .value("Not Found"))
                .andExpect(jsonPath("$.detail")
                        .value("Event not found: " + eventId));

        verifyCancellationInvocation();
    }

    // 8. Reject an invalid event UUID
    @Test
    void shouldRejectCancellationWithInvalidEventId()
            throws Exception {

        // Act and Assert
        mockMvc.perform(post(CANCEL_URL, "abc")
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(eventService);
    }

    // 9. Reject an unsupported response format
    @Test
    void shouldRejectCancellationWithUnsupportedAcceptHeader()
            throws Exception {

        // Act and Assert
        mockMvc.perform(post(CANCEL_URL, eventId)
                .accept(MediaType.TEXT_PLAIN))
                .andExpect(status().isNotAcceptable());

        verifyNoInteractions(eventService);
    }

    // 10. Include cancelled events in the general event collection
    @Test
    void shouldIncludeCancelledEventsInAllEvents()
            throws Exception {

        // Arrange
        EventDto activeEvent = createActiveEvent();

        when(eventService.getAllEvents())
                .thenReturn(List.of(activeEvent, cancelledEvent));

        // Act and Assert
        mockMvc.perform(get(ALL_EVENTS_URL)
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].status")
                        .value("ACTIVE"))
                .andExpect(jsonPath("$[1].id")
                        .value(eventId.toString()))
                .andExpect(jsonPath("$[1].title")
                        .value("Project Meeting"))
                .andExpect(jsonPath("$[1].status")
                        .value("CANCELLED"));

        verify(eventService).getAllEvents();
        verifyNoMoreInteractions(eventService);
    }

    // 11. Include cancelled events in a group's event collection
    @Test
    void shouldIncludeCancelledEventsInGroupEvents()
            throws Exception {

        // Arrange
        EventDto activeEvent = createActiveEvent();

        when(eventService.getEventsByGroup(groupId))
                .thenReturn(List.of(activeEvent, cancelledEvent));

        // Act and Assert
        mockMvc.perform(get(GROUP_EVENTS_URL, groupId)
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].groupId")
                        .value(groupId.toString()))
                .andExpect(jsonPath("$[0].status")
                        .value("ACTIVE"))
                .andExpect(jsonPath("$[1].id")
                        .value(eventId.toString()))
                .andExpect(jsonPath("$[1].groupId")
                        .value(groupId.toString()))
                .andExpect(jsonPath("$[1].status")
                        .value("CANCELLED"));

        verify(eventService).getEventsByGroup(groupId);
        verifyNoMoreInteractions(eventService);
    }

    // Helper: Simulate a successful cancellation
    private void mockSuccessfulCancellation() {

        when(eventService.cancelEvent(eventId))
                .thenReturn(cancelledEvent);
    }

    // Helper: Verify cancellation service invocation
    private void verifyCancellationInvocation() {

        verify(eventService).cancelEvent(eventId);

        verifyNoMoreInteractions(eventService);
    }

    // Helper: Create an active event for collection tests
    private EventDto createActiveEvent() {

        EventDto activeEvent = new EventDto();

        activeEvent.setId(UUID.randomUUID());
        activeEvent.setGroupId(groupId);
        activeEvent.setTitle("Study Session");
        activeEvent.setDescription("Prepare for the exam");
        activeEvent.setLocation("University");
        activeEvent.setStatus(EventStatus.ACTIVE);

        return activeEvent;
    }
}