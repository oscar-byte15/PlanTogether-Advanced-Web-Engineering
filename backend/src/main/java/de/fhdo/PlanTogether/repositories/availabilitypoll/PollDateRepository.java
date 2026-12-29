package de.fhdo.PlanTogether.repositories.availabilitypoll;

import de.fhdo.PlanTogether.entities.availabilitypoll.PollDate;
import org.springframework.data.repository.CrudRepository;

import java.util.UUID;

public interface PollDateRepository extends CrudRepository<PollDate, UUID> {}
