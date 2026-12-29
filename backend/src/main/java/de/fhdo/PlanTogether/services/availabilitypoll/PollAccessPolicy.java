package de.fhdo.PlanTogether.services.availabilitypoll;

import de.fhdo.PlanTogether.entities.availabilitypoll.AvailabilityPoll;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Central place for (poll) permissions
 * Currently allows everything
 * To restrict to e.g. event owners here later without changing the services
 */
@Component
public class PollAccessPolicy {

    public void assertCanManage(AvailabilityPoll poll, UUID actingUserId) {
    }
}