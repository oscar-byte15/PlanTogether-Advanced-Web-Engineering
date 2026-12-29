
package de.fhdo.PlanTogether.repositories;

import de.fhdo.PlanTogether.entities.eventparticipant.EventParticipant;

import org.springframework.data.repository.CrudRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EventParticipantRepository
        extends CrudRepository<EventParticipant, UUID> {

    List<EventParticipant> findByEventId(UUID eventId);

    Optional<EventParticipant> findByEventIdAndUserId(
        UUID eventId,
        UUID userId
    );
    List<EventParticipant> findByUserId(UUID userId);
}
