
package de.fhdo.PlanTogether.repositories;

import de.fhdo.PlanTogether.entities.group.Group;
import org.springframework.data.repository.CrudRepository;

import java.util.UUID;

public interface GroupRepository extends CrudRepository<Group, UUID> {
}
