package de.fhdo.PlanTogether.dto.availabilitypoll;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public class PollDateDto {
    private UUID id;
    private LocalDate day;
    private UUID pollId;
    private List<AvailabilityMarkDto> availabilityMarks;

    public PollDateDto() {
    }

    public PollDateDto(LocalDate day, UUID pollId) {
        this.day = day;
        this.pollId = pollId;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public LocalDate getDay() {
        return day;
    }

    public void setDay(LocalDate day) {
        this.day = day;
    }

    public UUID getPollId() {
        return pollId;
    }

    public void setPollId(UUID pollId) {
        this.pollId = pollId;
    }

    public List<AvailabilityMarkDto> getAvailabilityMarks() {
        return availabilityMarks;
    }

    public void setAvailabilityMarks(List<AvailabilityMarkDto> availabilityMarks) {
        this.availabilityMarks = availabilityMarks;
    }
}
