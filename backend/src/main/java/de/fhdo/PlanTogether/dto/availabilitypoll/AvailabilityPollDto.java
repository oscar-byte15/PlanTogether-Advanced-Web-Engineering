package de.fhdo.PlanTogether.dto.availabilitypoll;

import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public class AvailabilityPollDto {
    private UUID id;
    private LocalTime startTime;
    private LocalTime endTime;
    private String timeZoneId;
    private UUID eventId;
    private List<PollDateDto> pollDates;

    public AvailabilityPollDto() {
    }

    public AvailabilityPollDto(LocalTime startTime, LocalTime endTime, String timeZoneId, UUID eventId, List<PollDateDto> pollDates) {
        this.startTime = startTime;
        this.endTime = endTime;
        this.timeZoneId = timeZoneId;
        this.eventId = eventId;
        this.pollDates = pollDates;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public String getTimeZoneId() {
        return timeZoneId;
    }

    public void setTimeZoneId(String timeZoneId) {
        this.timeZoneId = timeZoneId;
    }

    public UUID getEventId() {
        return eventId;
    }

    public void setEventId(UUID eventId) {
        this.eventId = eventId;
    }

    public List<PollDateDto> getPollDates() {
        return pollDates;
    }

    public void setPollDates(List<PollDateDto> pollDates) {
        this.pollDates = pollDates;
    }
}
