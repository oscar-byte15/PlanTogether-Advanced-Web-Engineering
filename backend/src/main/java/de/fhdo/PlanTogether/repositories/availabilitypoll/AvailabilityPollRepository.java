package de.fhdo.PlanTogether.repositories.availabilitypoll;

import de.fhdo.PlanTogether.entities.availabilitypoll.AvailabilityPoll;
import org.springframework.data.repository.CrudRepository;

import java.util.Optional;
import java.util.UUID;

public interface AvailabilityPollRepository extends CrudRepository<AvailabilityPoll, UUID> {
    Optional<AvailabilityPoll> findByEventId(UUID eventId);
}