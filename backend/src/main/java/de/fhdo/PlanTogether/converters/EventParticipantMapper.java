
package de.fhdo.PlanTogether.converters;

import de.fhdo.PlanTogether.dto.eventparticipant.EventParticipantDto;
import de.fhdo.PlanTogether.entities.eventparticipant.EventParticipant;
import org.springframework.stereotype.Component;

@Component
public class EventParticipantMapper {

    public EventParticipantDto toDto(EventParticipant entity) {
        if (entity == null) {
            return null;
        }

        EventParticipantDto dto = new EventParticipantDto();

        dto.setId(entity.getId());
        dto.setEventId(entity.getEvent().getId());
        dto.setUserId(entity.getUser().getId());
        dto.setStatus(entity.getStatus());

        return dto;
    }
}
