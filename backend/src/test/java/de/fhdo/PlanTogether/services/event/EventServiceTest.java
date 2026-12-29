
package de.fhdo.PlanTogether.services.event;

import de.fhdo.PlanTogether.converters.EventMapper;
import de.fhdo.PlanTogether.dto.event.EventDto;
import de.fhdo.PlanTogether.entities.event.Event;
import de.fhdo.PlanTogether.entities.group.Group;
import de.fhdo.PlanTogether.repositories.EventRepository;
import de.fhdo.PlanTogether.repositories.GroupRepository;
import de.fhdo.PlanTogether.entities.event.EventStatus;
import de.fhdo.PlanTogether.exceptions.ResourceNotFoundException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class EventServiceTest {

    private EventRepository eventRepository;
    private GroupRepository groupRepository;
    private EventService eventService;

    @BeforeEach
    void setUp() {

        eventRepository = mock(EventRepository.class);
        groupRepository = mock(GroupRepository.class);

        EventMapper eventMapper = new EventMapper();

        eventService = new EventService(
                eventRepository,
                groupRepository,
                eventMapper);
    }

    @Test
    void shouldCreateEvent() {

        UUID groupId = UUID.randomUUID();

        Group group = new Group(
                "Study Group",
                "University group");

        when(groupRepository.findById(groupId))
                .thenReturn(Optional.of(group));

        when(eventRepository.save(any(Event.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        LocalDateTime start =
                LocalDateTime.of(2027, 1, 10, 10, 0);

        LocalDateTime end =
                LocalDateTime.of(2027, 1, 10, 12, 0);

        EventDto result = eventService.createEvent(
                groupId,
                "Project Meeting",
                "Discuss the project",
                "University",
                start,
                end);

        assertNotNull(result);
        assertEquals("Project Meeting",
                result.getTitle());
        assertEquals("University",
                result.getLocation());
        assertEquals(start, result.getStartDate());
        assertEquals(end, result.getEndDate());
        assertEquals(EventStatus.ACTIVE, result.getStatus());

        verify(eventRepository)
                .save(any(Event.class));
    }

    @Test
    void shouldRejectEmptyEventTitle() {

        UUID groupId = UUID.randomUUID();

        when(groupRepository.findById(groupId))
                .thenReturn(Optional.of(
                        new Group("Study Group", "Test")));

        assertThrows(
                IllegalArgumentException.class,
                () -> eventService.createEvent(
                        groupId,
                        "",
                        "Description",
                        "University",
                        null,
                        null)
        );

        verify(eventRepository, never())
                .save(any(Event.class));
    }

    @Test
    void shouldRejectInvalidEventDates() {

        UUID groupId = UUID.randomUUID();

        when(groupRepository.findById(groupId))
                .thenReturn(Optional.of(
                        new Group("Study Group", "Test")));

        LocalDateTime start =
                LocalDateTime.of(2027, 1, 10, 15, 0);

        LocalDateTime end =
                LocalDateTime.of(2027, 1, 10, 10, 0);

        assertThrows(
                IllegalArgumentException.class,
                () -> eventService.createEvent(
                        groupId,
                        "Invalid Meeting",
                        "Description",
                        "University",
                        start,
                        end)
        );

        verify(eventRepository, never())
                .save(any(Event.class));
    }

    @Test
void shouldGetUpcomingEvents() {

    // Arrange
    Event event = new Event();

    event.setTitle("Future Meeting");
    event.setStatus(EventStatus.ACTIVE);
    event.setStartDate(
            LocalDateTime.now().plusDays(3));

    when(eventRepository
            .findByStatusAndStartDateGreaterThanEqualOrderByStartDateAsc(
                    eq(EventStatus.ACTIVE),
                    any(LocalDateTime.class)))
            .thenReturn(List.of(event));

    // Act
    List<EventDto> result =
            eventService.getUpcomingEvents();

    // Assert
    assertEquals(1, result.size());

    assertEquals("Future Meeting",
            result.get(0).getTitle());

    assertEquals(EventStatus.ACTIVE,
            result.get(0).getStatus());

    verify(eventRepository)
            .findByStatusAndStartDateGreaterThanEqualOrderByStartDateAsc(
                    eq(EventStatus.ACTIVE),
                    any(LocalDateTime.class));
}

    @Test
    void shouldCancelActiveEvent() {

            // Arrange
            UUID eventId = UUID.randomUUID();

            Event event = new Event();
            event.setTitle("Project Meeting");
            event.setStatus(EventStatus.ACTIVE);

            when(eventRepository.findById(eventId))
                            .thenReturn(Optional.of(event));

            when(eventRepository.save(any(Event.class)))
                            .thenAnswer(invocation -> invocation.getArgument(0));

            // Act
            EventDto result = eventService.cancelEvent(eventId);

            // Assert
            assertNotNull(result);
            assertEquals(EventStatus.CANCELLED, result.getStatus());
            assertEquals(EventStatus.CANCELLED, event.getStatus());
            assertEquals("Project Meeting", result.getTitle());

            verify(eventRepository).findById(eventId);
            verify(eventRepository).save(event);
            verify(eventRepository, never()).delete(any(Event.class));
    }

    @Test
    void shouldNotCancelEventTwice() {

            // Arrange
            UUID eventId = UUID.randomUUID();

            Event event = new Event();
            event.setTitle("Project Meeting");
            event.setStatus(EventStatus.CANCELLED);

            when(eventRepository.findById(eventId))
                            .thenReturn(Optional.of(event));

            // Act
            EventDto result = eventService.cancelEvent(eventId);

            // Assert
            assertNotNull(result);
            assertEquals(EventStatus.CANCELLED, result.getStatus());

            verify(eventRepository).findById(eventId);

            verify(eventRepository, never())
                            .save(any(Event.class));
    }

    @Test
    void shouldRejectCancellationOfMissingEvent() {

            // Arrange
            UUID eventId = UUID.randomUUID();

            when(eventRepository.findById(eventId))
                            .thenReturn(Optional.empty());

            // Act and Assert
            assertThrows(
                            ResourceNotFoundException.class,
                            () -> eventService.cancelEvent(eventId));

            verify(eventRepository).findById(eventId);

            verify(eventRepository, never())
                            .save(any(Event.class));
    }

    @Test
    void shouldStillRetrieveCancelledEvent() {

            // Arrange
            UUID eventId = UUID.randomUUID();

            Event event = new Event();
            event.setTitle("Project Meeting");
            event.setLocation("University");
            event.setStatus(EventStatus.CANCELLED);

            when(eventRepository.findById(eventId))
                            .thenReturn(Optional.of(event));

            // Act
            EventDto result = eventService.getEvent(eventId);

            // Assert
            assertNotNull(result);
            assertEquals(EventStatus.CANCELLED, result.getStatus());
            assertEquals("Project Meeting", result.getTitle());
            assertEquals("University", result.getLocation());

            verify(eventRepository).findById(eventId);
    }

    @Test
    void shouldRejectUpdatingCancelledEvent() {

            // Arrange
            UUID eventId = UUID.randomUUID();

            Event event = new Event();
            event.setTitle("Original Meeting");
            event.setStatus(EventStatus.CANCELLED);

            when(eventRepository.findById(eventId))
                            .thenReturn(Optional.of(event));

            // Act and Assert
            IllegalStateException exception = assertThrows(
                            IllegalStateException.class,
                            () -> eventService.updateEvent(
                                            eventId,
                                            "Updated Meeting",
                                            "Updated description",
                                            "University",
                                            null,
                                            null));

            assertEquals(
                            "Cancelled events cannot be edited",
                            exception.getMessage());

            assertEquals("Original Meeting", event.getTitle());
            assertEquals(EventStatus.CANCELLED, event.getStatus());

            verify(eventRepository, never())
                            .save(any(Event.class));
    }

    @Test
    void shouldUpdateActiveEvent() {

            // Arrange
            UUID eventId = UUID.randomUUID();

            Event event = new Event();
            event.setTitle("Original Meeting");
            event.setStatus(EventStatus.ACTIVE);

            when(eventRepository.findById(eventId))
                            .thenReturn(Optional.of(event));

            when(eventRepository.save(any(Event.class)))
                            .thenAnswer(invocation -> invocation.getArgument(0));

            LocalDateTime start = LocalDateTime.now().plusDays(3);

            LocalDateTime end = start.plusHours(2);

            // Act
            EventDto result = eventService.updateEvent(
                            eventId,
                            "Updated Meeting",
                            "Updated description",
                            "Library",
                            start,
                            end);

            // Assert
            assertNotNull(result);
            assertEquals("Updated Meeting", result.getTitle());
            assertEquals("Updated description", result.getDescription());
            assertEquals("Library", result.getLocation());
            assertEquals(start, result.getStartDate());
            assertEquals(end, result.getEndDate());
            assertEquals(EventStatus.ACTIVE, result.getStatus());

            verify(eventRepository).save(event);
    }

    @Test
    void shouldRejectEventDescriptionExceeding2000Characters() {

            // Arrange
            UUID groupId = UUID.randomUUID();

            Group group = new Group(
                            "Study Group",
                            "University group");

            when(groupRepository.findById(groupId))
                            .thenReturn(Optional.of(group));

            String description = "a".repeat(2001);

            // Act and Assert
            IllegalArgumentException exception = assertThrows(
                            IllegalArgumentException.class,
                            () -> eventService.createEvent(
                                            groupId,
                                            "Project Meeting",
                                            description,
                                            "University",
                                            null,
                                            null));

            assertEquals(
                            "Event description must not exceed 2000 characters",
                            exception.getMessage());

            verify(eventRepository, never())
                            .save(any(Event.class));
    }

    @Test
    void shouldAcceptEventDescriptionWithExactly2000Characters() {

            // Arrange
            UUID groupId = UUID.randomUUID();

            Group group = new Group(
                            "Study Group",
                            "University group");

            when(groupRepository.findById(groupId))
                            .thenReturn(Optional.of(group));

            when(eventRepository.save(any(Event.class)))
                            .thenAnswer(invocation -> invocation.getArgument(0));

            String description = "a".repeat(2000);

            // Act
            EventDto result = eventService.createEvent(
                            groupId,
                            "Project Meeting",
                            description,
                            "University",
                            null,
                            null);

            // Assert
            assertNotNull(result);
            assertEquals(description, result.getDescription());

            verify(eventRepository).save(any(Event.class));
    }

    @Test
    void shouldRejectEventLocationExceeding255Characters() {

            // Arrange
            UUID groupId = UUID.randomUUID();

            Group group = new Group(
                            "Study Group",
                            "University group");

            when(groupRepository.findById(groupId))
                            .thenReturn(Optional.of(group));

            String location = "a".repeat(256);

            // Act and Assert
            IllegalArgumentException exception = assertThrows(
                            IllegalArgumentException.class,
                            () -> eventService.createEvent(
                                            groupId,
                                            "Project Meeting",
                                            "Discuss the project",
                                            location,
                                            null,
                                            null));

            assertEquals(
                            "Event location must not exceed 255 characters",
                            exception.getMessage());

            verify(eventRepository, never())
                            .save(any(Event.class));
    }

    @Test
    void shouldAcceptEventLocationWithExactly255Characters() {

            // Arrange
            UUID groupId = UUID.randomUUID();

            Group group = new Group(
                            "Study Group",
                            "University group");

            when(groupRepository.findById(groupId))
                            .thenReturn(Optional.of(group));

            when(eventRepository.save(any(Event.class)))
                            .thenAnswer(invocation -> invocation.getArgument(0));

            String location = "a".repeat(255);

            // Act
            EventDto result = eventService.createEvent(
                            groupId,
                            "Project Meeting",
                            "Discuss the project",
                            location,
                            null,
                            null);

            // Assert
            assertNotNull(result);
            assertEquals(location, result.getLocation());

            verify(eventRepository).save(any(Event.class));
    }

    @Test
    void shouldCreateEventWithoutDescriptionAndLocation() {

            // Arrange
            UUID groupId = UUID.randomUUID();

            Group group = new Group(
                            "Study Group",
                            "University group");

            when(groupRepository.findById(groupId))
                            .thenReturn(Optional.of(group));

            when(eventRepository.save(any(Event.class)))
                            .thenAnswer(invocation -> invocation.getArgument(0));

            // Act
            EventDto result = eventService.createEvent(
                            groupId,
                            "Study Session",
                            null,
                            null,
                            null,
                            null);

            // Assert
            assertNotNull(result);
            assertEquals("Study Session", result.getTitle());
            assertNull(result.getDescription());
            assertNull(result.getLocation());
            assertEquals(EventStatus.ACTIVE, result.getStatus());

            verify(eventRepository).save(any(Event.class));
    }

    @Test
    void shouldRejectUpdatingEventWithTooLongDescription() {

            // Arrange
            UUID eventId = UUID.randomUUID();

            Event event = new Event();
            event.setTitle("Movie Night");
            event.setDescription("Watch a movie");
            event.setLocation("Cinema");
            event.setStatus(EventStatus.ACTIVE);

            when(eventRepository.findById(eventId))
                            .thenReturn(Optional.of(event));

            String invalidDescription = "a".repeat(2001);

            // Act and Assert
            IllegalArgumentException exception = assertThrows(
                            IllegalArgumentException.class,
                            () -> eventService.updateEvent(
                                            eventId,
                                            "Cinema Evening",
                                            invalidDescription,
                                            "Dortmund",
                                            null,
                                            null));

            assertEquals(
                            "Event description must not exceed 2000 characters",
                            exception.getMessage());

            // Verify that the original event remains unchanged
            assertEquals("Movie Night", event.getTitle());
            assertEquals("Watch a movie", event.getDescription());
            assertEquals("Cinema", event.getLocation());
            assertEquals(EventStatus.ACTIVE, event.getStatus());

            verify(eventRepository).findById(eventId);

            verify(eventRepository, never())
                            .save(any(Event.class));
    }

    @Test
    void shouldRejectUpdatingEventWithTooLongLocation() {

            // Arrange
            UUID eventId = UUID.randomUUID();

            Event event = new Event();
            event.setTitle("Movie Night");
            event.setDescription("Watch a movie");
            event.setLocation("Cinema");
            event.setStatus(EventStatus.ACTIVE);

            when(eventRepository.findById(eventId))
                            .thenReturn(Optional.of(event));

            String invalidLocation = "a".repeat(256);

            // Act and Assert
            IllegalArgumentException exception = assertThrows(
                            IllegalArgumentException.class,
                            () -> eventService.updateEvent(
                                            eventId,
                                            "Cinema Evening",
                                            "Watch a new movie",
                                            invalidLocation,
                                            null,
                                            null));

            assertEquals(
                            "Event location must not exceed 255 characters",
                            exception.getMessage());

            // Verify that the original event remains unchanged
            assertEquals("Movie Night", event.getTitle());
            assertEquals("Watch a movie", event.getDescription());
            assertEquals("Cinema", event.getLocation());
            assertEquals(EventStatus.ACTIVE, event.getStatus());

            verify(eventRepository).findById(eventId);

            verify(eventRepository, never())
                            .save(any(Event.class));
    }

    @Test
    void shouldRejectNullEventId() {

            // Act and Assert
            IllegalArgumentException exception = assertThrows(
                            IllegalArgumentException.class,
                            () -> eventService.getEvent(null));

            assertEquals("Event ID is required",
                            exception.getMessage());

            verifyNoInteractions(eventRepository);
    }

    @Test
    void shouldRejectCreatingEventWithoutGroupId() {

            // Act and Assert
            IllegalArgumentException exception = assertThrows(
                            IllegalArgumentException.class,
                            () -> eventService.createEvent(
                                            null,
                                            "Project Meeting",
                                            "Discuss the project",
                                            "University",
                                            null,
                                            null));

            assertEquals("Group ID is required",
                            exception.getMessage());

            verifyNoInteractions(groupRepository);
            verifyNoInteractions(eventRepository);
    }
}
