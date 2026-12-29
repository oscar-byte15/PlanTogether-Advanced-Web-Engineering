package de.fhdo.PlanTogether.converters.availabilitypoll;

import de.fhdo.PlanTogether.dto.availabilitypoll.PollDateDto;
import de.fhdo.PlanTogether.entities.availabilitypoll.AvailabilityMark;
import de.fhdo.PlanTogether.entities.availabilitypoll.PollDate;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class PollDateMapper {
    private final AvailabilityMarkMapper markMapper;

    public PollDateMapper(AvailabilityMarkMapper markMapper) {
        this.markMapper = markMapper;
    }

    public PollDateDto pollDateToDto(PollDate pollDate) {
        if (pollDate == null) {
            return null;
        }

        PollDateDto dto = new PollDateDto();

        dto.setId(pollDate.getId());
        dto.setDay(pollDate.getDay());
        dto.setPollId(pollDate.getPoll() != null ? pollDate.getPoll().getId() : null);
        dto.setAvailabilityMarks(markMapper.availabilityMarkSetToDtoList(pollDate.getAvailabilityMarks()));

        return dto;
    }

    public PollDate dtoToPollDate(PollDateDto dto) {
        if (dto == null) {
            return null;
        }

        PollDate pollDate = new PollDate();

        pollDate.setId(dto.getId());
        pollDate.setDay(dto.getDay());

        if (dto.getAvailabilityMarks() != null) {
            Set<AvailabilityMark> marks = markMapper.dtoListToAvailabilityMarkSet(dto.getAvailabilityMarks());
            for (AvailabilityMark mark : marks) {
                mark.setPollDate(pollDate);
            }
            pollDate.setAvailabilityMarks(marks);
        }

        return pollDate;
    }

    protected List<PollDateDto> pollDateSetToDtoList(Set<PollDate> set) {
        if (set == null) {
            return null;
        }

        List<PollDateDto> result = new ArrayList<PollDateDto>();
        set.stream()
                .sorted(Comparator.comparing(PollDate::getDay))
                .forEach(pollDate -> result.add(pollDateToDto(pollDate)));

        return result;
    }

    protected Set<PollDate> dtoListToPollDateSet(List<PollDateDto> list) {
        if (list == null) {
            return null;
        }

        Set<PollDate> result = new HashSet<PollDate>();
        for (PollDateDto pollDateDto : list) {
            result.add(dtoToPollDate(pollDateDto));
        }

        return result;
    }
}