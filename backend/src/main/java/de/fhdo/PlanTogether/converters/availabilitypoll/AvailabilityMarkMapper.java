package de.fhdo.PlanTogether.converters.availabilitypoll;

import de.fhdo.PlanTogether.converters.UserMapper;
import de.fhdo.PlanTogether.dto.availabilitypoll.AvailabilityMarkDto;
import de.fhdo.PlanTogether.entities.availabilitypoll.AvailabilityMark;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class AvailabilityMarkMapper {
    private final UserMapper userMapper;

    public AvailabilityMarkMapper(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    public AvailabilityMarkDto availabilityMarkToDto(AvailabilityMark mark) {
        if (mark == null) {
            return null;
        }

        AvailabilityMarkDto dto = new AvailabilityMarkDto();

        dto.setId(mark.getId());
        dto.setStartTime(mark.getStartTime());
        dto.setEndTime(mark.getEndTime());
        dto.setUpdatedAt(mark.getUpdatedAt());
        dto.setPollDateId(mark.getPollDate() != null ? mark.getPollDate().getId() : null);
        dto.setUser(userMapper.userToDto(mark.getUser()));

        return dto;
    }

    public AvailabilityMark dtoToAvailabilityMark(AvailabilityMarkDto dto) {
        if (dto == null) {
            return null;
        }

        AvailabilityMark mark = new AvailabilityMark();

        mark.setId(dto.getId());
        mark.setStartTime(dto.getStartTime());
        mark.setEndTime(dto.getEndTime());

        return mark;
    }

    protected List<AvailabilityMarkDto> availabilityMarkSetToDtoList(Set<AvailabilityMark> set) {
        if (set == null) {
            return null;
        }

        List<AvailabilityMarkDto> result = new ArrayList<AvailabilityMarkDto>();
        set.stream()
                .sorted(Comparator.comparing(AvailabilityMark::getStartTime))
                .forEach(mark -> result.add(availabilityMarkToDto(mark)));

        return result;
    }

    protected Set<AvailabilityMark> dtoListToAvailabilityMarkSet(List<AvailabilityMarkDto> list) {
        if (list == null) {
            return null;
        }

        Set<AvailabilityMark> result = new HashSet<AvailabilityMark>();
        for (AvailabilityMarkDto markDto : list) {
            result.add(dtoToAvailabilityMark(markDto));
        }

        return result;
    }
}