
package de.fhdo.PlanTogether.converters;

import de.fhdo.PlanTogether.dto.event.EventDto;
import de.fhdo.PlanTogether.entities.event.Event;
import org.springframework.stereotype.Component;

@Component
public class EventMapper {

    public EventDto eventToDto(Event event) {

        if (event == null) {
            return null;
        }

        EventDto dto = new EventDto();

        dto.setId(event.getId());
        dto.setTitle(event.getTitle());
        dto.setDescription(event.getDescription());
        dto.setLocation(event.getLocation());
        dto.setStartDate(event.getStartDate());
        dto.setEndDate(event.getEndDate());
        dto.setStatus(event.getStatus());

        if (event.getGroup() != null) {
            dto.setGroupId(event.getGroup().getId());
        }

        return dto;
    }
}
