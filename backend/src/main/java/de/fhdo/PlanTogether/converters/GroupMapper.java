
package de.fhdo.PlanTogether.converters;

import de.fhdo.PlanTogether.dto.group.GroupDto;
import de.fhdo.PlanTogether.entities.group.Group;
import org.springframework.stereotype.Component;

@Component
public class GroupMapper {

    public GroupDto groupToDto(Group group) {

        if (group == null) {
            return null;
        }

        GroupDto dto = new GroupDto();

        dto.setId(group.getId());
        dto.setName(group.getName());
        dto.setDescription(group.getDescription());
        dto.setCreatedAt(group.getCreatedAt());

        return dto;
    }
}
