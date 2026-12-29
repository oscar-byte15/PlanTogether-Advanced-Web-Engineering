package de.fhdo.PlanTogether.repositories;

import de.fhdo.PlanTogether.entities.event.Event;
import de.fhdo.PlanTogether.entities.event.EventStatus;
import de.fhdo.PlanTogether.entities.group.Group;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
class EventRepositoryTest {

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private GroupRepository groupRepository;

    @Test
    void shouldReturnOnlyActiveUpcomingEvents() {

        // Arrange
        Group group = groupRepository.save(
                new Group("Study Group", "Test group"));

        LocalDateTime now = LocalDateTime.of(2027, 1, 10, 10, 0);

        createEvent(
                "Workshop",
                now.plusDays(3),
                EventStatus.ACTIVE,
                group);

        createEvent(
                "Project Meeting",
                now.plusDays(1),
                EventStatus.ACTIVE,
                group);

        createEvent(
                "Birthday Party",
                now.plusDays(1),
                EventStatus.CANCELLED,
                group);

        createEvent(
                "Study Session",
                now.minusDays(1),
                EventStatus.ACTIVE,
                group);

        createEvent(
                "Group Dinner",
                null,
                EventStatus.ACTIVE,
                group);

        // Act
        List<Event> result = eventRepository
                .findByStatusAndStartDateGreaterThanEqualOrderByStartDateAsc(
                        EventStatus.ACTIVE,
                        now);

        // Assert
        assertEquals(2, result.size());

        assertEquals("Project Meeting",
                result.get(0).getTitle());

        assertEquals("Workshop",
                result.get(1).getTitle());

        assertTrue(result.stream().allMatch(
                event -> event.getStatus() == EventStatus.ACTIVE));
    }

    // Helper method for creating test events
    private void createEvent(
            String title,
            LocalDateTime startDate,
            EventStatus status,
            Group group) {

        Event event = new Event();

        event.setTitle(title);
        event.setGroup(group);
        event.setLocation("University");
        event.setStartDate(startDate);
        event.setStatus(status);

        if (startDate != null) {
            event.setEndDate(startDate.plusHours(2));
        }

        eventRepository.save(event);
    }
}