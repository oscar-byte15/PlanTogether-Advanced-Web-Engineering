package de.fhdo.PlanTogether.repositories;

import de.fhdo.PlanTogether.entities.event.Event;
import de.fhdo.PlanTogether.entities.event.EventStatus;

import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.CrudRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface EventRepository extends CrudRepository<Event, UUID> {

    // Find all events belonging to a specific group.
    List<Event> findByGroupId(UUID groupId);

    // Find a paginated subset of events belonging to a group.
    List<Event> findByGroupId(
            UUID groupId,
            Pageable pageable);

    // Find upcoming active events ordered by their starting date.
    List<Event> findByStatusAndStartDateGreaterThanEqualOrderByStartDateAsc(
            EventStatus status,
            LocalDateTime date);
}