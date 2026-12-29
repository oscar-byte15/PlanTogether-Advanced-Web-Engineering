package de.fhdo.PlanTogether.converters.availabilitypoll;

import de.fhdo.PlanTogether.dto.availabilitypoll.AvailabilityPollDto;
import de.fhdo.PlanTogether.entities.availabilitypoll.AvailabilityPoll;
import de.fhdo.PlanTogether.entities.availabilitypoll.PollDate;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class AvailabilityPollMapper {
    private final PollDateMapper pollDateMapper;

    public AvailabilityPollMapper(PollDateMapper pollDateMapper) {
        this.pollDateMapper = pollDateMapper;
    }

    public AvailabilityPollDto availabilityPollToDto(AvailabilityPoll poll) {
        if (poll == null) {
            return null;
        }

        AvailabilityPollDto dto = new AvailabilityPollDto();

        dto.setId(poll.getId());
        dto.setStartTime(poll.getStartTime());
        dto.setEndTime(poll.getEndTime());
        dto.setTimeZoneId(poll.getTimeZoneId());
        dto.setEventId(poll.getEvent() != null ? poll.getEvent().getId() : null);
        dto.setPollDates(pollDateMapper.pollDateSetToDtoList(poll.getPollDates()));

        return dto;
    }

    public AvailabilityPoll dtoToAvailabilityPoll(AvailabilityPollDto dto) {
        if (dto == null) {
            return null;
        }

        AvailabilityPoll poll = new AvailabilityPoll();

        poll.setId(dto.getId());
        poll.setStartTime(dto.getStartTime());
        poll.setEndTime(dto.getEndTime());
        poll.setTimeZoneId(dto.getTimeZoneId());

        if (dto.getPollDates() != null) {
            Set<PollDate> pollDates = pollDateMapper.dtoListToPollDateSet(dto.getPollDates());
            for (PollDate pollDate : pollDates) {
                pollDate.setPoll(poll);
            }
            poll.setPollDates(pollDates);
        }

        return poll;
    }
}