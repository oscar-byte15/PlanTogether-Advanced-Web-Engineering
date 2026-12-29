package de.fhdo.PlanTogether.repositories;

import de.fhdo.PlanTogether.entities.user.User;
import org.springframework.data.repository.CrudRepository;

import java.util.UUID;

public interface UserRepository extends CrudRepository<User, UUID> {
}
