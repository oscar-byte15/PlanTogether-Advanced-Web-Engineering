package de.fhdo.PlanTogether.services.event;

import de.fhdo.PlanTogether.converters.EventMapper;
import de.fhdo.PlanTogether.dto.event.EventDto;
import de.fhdo.PlanTogether.entities.event.Event;
import de.fhdo.PlanTogether.entities.event.EventStatus;
import de.fhdo.PlanTogether.entities.group.Group;
import de.fhdo.PlanTogether.exceptions.ResourceNotFoundException;
import de.fhdo.PlanTogether.repositories.EventRepository;
import de.fhdo.PlanTogether.repositories.GroupRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
class EventPaginationTest {

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private GroupRepository groupRepository;

    private EventService eventService;

    private Group group;

    @BeforeEach
    void setUp() {

        eventService = new EventService(
                eventRepository,
                groupRepository,
                new EventMapper());

        group = groupRepository.save(
                new Group(
                        "Pagination Test Group",
                        "Testing event pagination"));
    }

    // ============================================================
    // Successful pagination
    // ============================================================

    // 01. Retrieve the first page
    @Test
    void shouldReturnFirstPage() {

        // Arrange
        createEvents(25);

        // Act
        List<EventDto> result = eventService.getEventsByGroup(
                group.getId(), 0, 10);

        // Assert
        assertEquals(10, result.size());
        assertEquals("Event 001", result.get(0).getTitle());
        assertEquals("Event 010", result.get(9).getTitle());
    }

    // 02. Retrieve the second page
    @Test
    void shouldReturnSecondPage() {

        // Arrange
        createEvents(25);

        // Act
        List<EventDto> result = eventService.getEventsByGroup(
                group.getId(), 1, 10);

        // Assert
        assertEquals(10, result.size());
        assertEquals("Event 011", result.get(0).getTitle());
        assertEquals("Event 020", result.get(9).getTitle());
    }

    // 03. Retrieve an incomplete final page
    @Test
    void shouldReturnRemainingEventsOnLastPage() {

        // Arrange
        createEvents(25);

        // Act
        List<EventDto> result = eventService.getEventsByGroup(
                group.getId(), 2, 10);

        // Assert
        assertEquals(5, result.size());
        assertEquals("Event 021", result.get(0).getTitle());
        assertEquals("Event 025", result.get(4).getTitle());
    }

    // 04. Retrieve a page beyond the available data
    @Test
    void shouldReturnEmptyListForPageBeyondAvailableEvents() {

        // Arrange
        createEvents(10);

        // Act
        List<EventDto> result = eventService.getEventsByGroup(
                group.getId(), 5, 10);

        // Assert
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    // 05. Retrieve events belonging to an empty group
    @Test
    void shouldReturnEmptyListForGroupWithoutEvents() {

        // Act
        List<EventDto> result = eventService.getEventsByGroup(
                group.getId(), 0, 10);

        // Assert
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    // 06. Exclude events belonging to other groups
    @Test
    void shouldOnlyReturnEventsBelongingToRequestedGroup() {

        // Arrange
        createEvents(5);

        Group otherGroup = groupRepository.save(
                new Group(
                        "Other Group",
                        "Different group"));

        createEvent("Other Event", otherGroup);

        // Act
        List<EventDto> result = eventService.getEventsByGroup(
                group.getId(), 0, 10);

        // Assert
        assertEquals(5, result.size());

        assertTrue(result.stream()
                .allMatch(event -> group.getId().equals(event.getGroupId())));

        assertFalse(result.stream()
                .anyMatch(event -> "Other Event".equals(event.getTitle())));
    }

    // ============================================================
    // Sorting and consistency
    // ============================================================

    // 07. Verify alphabetical ordering
    @Test
    void shouldSortEventsAlphabeticallyByTitle() {

        // Arrange
        createEvent("Workshop", group);
        createEvent("Birthday Party", group);
        createEvent("Java Meeting", group);

        // Act
        List<EventDto> result = eventService.getEventsByGroup(
                group.getId(), 0, 10);

        // Assert
        assertEquals(3, result.size());

        assertEquals("Birthday Party", result.get(0).getTitle());
        assertEquals("Java Meeting", result.get(1).getTitle());
        assertEquals("Workshop", result.get(2).getTitle());
    }

    // 08. Verify consistent pagination for equal titles
    @Test
    void shouldReturnConsistentPagesForDuplicateTitles() {

        // Arrange
        createEvent("Meeting", group);
        createEvent("Meeting", group);
        createEvent("Meeting", group);
        createEvent("Meeting", group);

        // Act
        List<EventDto> firstRequest = eventService.getEventsByGroup(
                group.getId(), 0, 2);

        List<EventDto> repeatedRequest = eventService.getEventsByGroup(
                group.getId(), 0, 2);

        List<EventDto> secondPage = eventService.getEventsByGroup(
                group.getId(), 1, 2);

        // Assert
        assertEquals(2, firstRequest.size());
        assertEquals(2, repeatedRequest.size());
        assertEquals(2, secondPage.size());

        assertEquals(
                firstRequest.stream().map(EventDto::getId).toList(),
                repeatedRequest.stream().map(EventDto::getId).toList());

        Set<UUID> allIds = new HashSet<>();

        firstRequest.forEach(event -> allIds.add(event.getId()));
        secondPage.forEach(event -> allIds.add(event.getId()));

        assertEquals(4, allIds.size());
    }

    // 09. Verify consecutive pages do not overlap
    @Test
    void shouldNotReturnDuplicateEventsAcrossPages() {

        // Arrange
        createEvents(20);

        // Act
        List<EventDto> firstPage = eventService.getEventsByGroup(
                group.getId(), 0, 10);

        List<EventDto> secondPage = eventService.getEventsByGroup(
                group.getId(), 1, 10);

        // Assert
        Set<UUID> ids = new HashSet<>();

        for (EventDto event : firstPage) {
            assertTrue(ids.add(event.getId()));
        }

        for (EventDto event : secondPage) {
            assertTrue(ids.add(event.getId()));
        }

        assertEquals(20, ids.size());
    }

    // ============================================================
    // Event lifecycle
    // ============================================================

    // 10. Preserve cancelled event visibility
    @Test
    void shouldIncludeCancelledEvents() {

        // Arrange
        Event event = createEvent("Movie Night", group);

        event.setStatus(EventStatus.CANCELLED);

        eventRepository.save(event);

        // Act
        List<EventDto> result = eventService.getEventsByGroup(
                group.getId(), 0, 10);

        // Assert
        assertEquals(1, result.size());

        assertEquals(EventStatus.CANCELLED,
                result.get(0).getStatus());
    }

    // 11. Include events without finalized dates
    @Test
    void shouldIncludeEventsWithoutDates() {

        // Arrange
        Event event = new Event();

        event.setTitle("Planning Meeting");
        event.setGroup(group);
        event.setStatus(EventStatus.ACTIVE);

        eventRepository.save(event);

        // Act
        List<EventDto> result = eventService.getEventsByGroup(
                group.getId(), 0, 10);

        // Assert
        assertEquals(1, result.size());

        assertNull(result.get(0).getStartDate());
        assertNull(result.get(0).getEndDate());

        assertEquals("Planning Meeting",
                result.get(0).getTitle());
    }

    // ============================================================
    // Boundary values
    // ============================================================

    // 12. Accept minimum page size
    @Test
    void shouldAcceptPageSizeOfOne() {

        // Arrange
        createEvents(5);

        // Act
        List<EventDto> result = eventService.getEventsByGroup(
                group.getId(), 0, 1);

        // Assert
        assertEquals(1, result.size());
        assertEquals("Event 001", result.get(0).getTitle());
    }

    // 13. Accept maximum page size
    @Test
    void shouldAcceptPageSizeOfFifty() {

        // Arrange
        createEvents(55);

        // Act
        List<EventDto> result = eventService.getEventsByGroup(
                group.getId(), 0, 50);

        // Assert
        assertEquals(50, result.size());
        assertEquals("Event 001", result.get(0).getTitle());
        assertEquals("Event 050", result.get(49).getTitle());
    }

    // ============================================================
    // Invalid pagination arguments
    // ============================================================

    // 14. Reject negative page numbers
    @Test
    void shouldRejectNegativePageNumber() {

        // Act and Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> eventService.getEventsByGroup(
                        group.getId(), -1, 10));

        assertEquals(
                "Page number must be zero or greater",
                exception.getMessage());
    }

    // 15. Reject zero page size
    @Test
    void shouldRejectZeroPageSize() {

        // Act and Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> eventService.getEventsByGroup(
                        group.getId(), 0, 0));

        assertEquals(
                "Page size must be between 1 and 50",
                exception.getMessage());
    }

    // 16. Reject negative page size
    @Test
    void shouldRejectNegativePageSize() {

        // Act and Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> eventService.getEventsByGroup(
                        group.getId(), 0, -5));

        assertEquals(
                "Page size must be between 1 and 50",
                exception.getMessage());
    }

    // 17. Reject page sizes exceeding 50
    @Test
    void shouldRejectPageSizeExceedingFifty() {

        // Act and Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> eventService.getEventsByGroup(
                        group.getId(), 0, 51));

        assertEquals(
                "Page size must be between 1 and 50",
                exception.getMessage());
    }

    // 18. Reject offsets exceeding the JPA range
    @Test
    void shouldRejectExcessivelyLargePageOffset() {

        // Act and Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> eventService.getEventsByGroup(
                        group.getId(), Integer.MAX_VALUE, 50));

        assertEquals(
                "Requested page is too large",
                exception.getMessage());
    }

    // ============================================================
    // Group validation
    // ============================================================

    // 19. Reject a nonexistent group
    @Test
    void shouldRejectNonexistentGroup() {

        // Arrange
        UUID missingGroupId = UUID.randomUUID();

        // Act and Assert
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> eventService.getEventsByGroup(
                        missingGroupId, 0, 10));

        assertEquals(
                "Group not found: " + missingGroupId,
                exception.getMessage());
    }

    // 20. Reject a missing group ID
    @Test
    void shouldRejectNullGroupId() {

        // Act and Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> eventService.getEventsByGroup(
                        null, 0, 10));

        assertEquals(
                "Group ID is required",
                exception.getMessage());
    }

    // ============================================================
    // Existing REST compatibility
    // ============================================================

    // 21. Preserve existing unpaginated retrieval
    @Test
    void shouldPreserveUnpaginatedGroupEventRetrieval() {

        // Arrange
        createEvents(55);

        // Act
        List<EventDto> allEvents = eventService.getEventsByGroup(group.getId());

        List<EventDto> paginatedEvents = eventService.getEventsByGroup(
                group.getId(), 0, 10);

        // Assert
        assertEquals(55, allEvents.size());
        assertEquals(10, paginatedEvents.size());
    }

    // ============================================================
    // Test helpers
    // ============================================================

    private void createEvents(int count) {

        for (int i = 1; i <= count; i++) {

            String title = String.format(
                    java.util.Locale.ROOT,
                    "Event %03d",
                    i);

            createEvent(title, group);
        }
    }

    private Event createEvent(
            String title,
            Group eventGroup) {

        Event event = new Event();

        event.setTitle(title);
        event.setDescription("Pagination test event");
        event.setLocation("University");
        event.setGroup(eventGroup);
        event.setStatus(EventStatus.ACTIVE);

        event.setStartDate(
                LocalDateTime.of(2027, 1, 15, 10, 0));

        event.setEndDate(
                LocalDateTime.of(2027, 1, 15, 12, 0));

        return eventRepository.save(event);
    }
}