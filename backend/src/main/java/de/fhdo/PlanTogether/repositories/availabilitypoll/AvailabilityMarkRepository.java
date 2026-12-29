package de.fhdo.PlanTogether.repositories.availabilitypoll;

import de.fhdo.PlanTogether.entities.availabilitypoll.AvailabilityMark;
import org.springframework.data.repository.CrudRepository;

import java.util.UUID;

public interface AvailabilityMarkRepository extends CrudRepository<AvailabilityMark, UUID> {}
