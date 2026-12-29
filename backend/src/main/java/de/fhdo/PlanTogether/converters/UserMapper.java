package de.fhdo.PlanTogether.converters;

import de.fhdo.PlanTogether.dto.user.UserDto;
import de.fhdo.PlanTogether.entities.user.User;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {
    public UserDto userToDto(User user) {
        if (user == null) {
            return null;
        }

        UserDto dto = new UserDto();
        dto.setId(user.getId());
        return dto;
    }

    public User dtoToUser(UserDto dto) {
        if (dto == null) {
            return null;
        }

        User user = new User();
        user.setId(dto.getId());
        return user;
    }
}
