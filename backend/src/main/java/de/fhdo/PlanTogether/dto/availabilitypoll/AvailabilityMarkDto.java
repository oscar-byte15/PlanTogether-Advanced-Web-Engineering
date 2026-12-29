package de.fhdo.PlanTogether.dto.availabilitypoll;

import de.fhdo.PlanTogether.dto.user.UserDto;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

public class AvailabilityMarkDto {
    private UUID id;
    private LocalTime startTime;
    private LocalTime endTime;
    private LocalDateTime updatedAt;
    private UUID pollDateId;
    private UserDto user;

    public AvailabilityMarkDto() {
    }

    public AvailabilityMarkDto(LocalTime startTime, LocalTime endTime, UUID pollDateId, UserDto user) {
        this.startTime = startTime;
        this.endTime = endTime;
        this.pollDateId = pollDateId;
        this.user = user;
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

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public UUID getPollDateId() {
        return pollDateId;
    }

    public void setPollDateId(UUID pollDateId) {
        this.pollDateId = pollDateId;
    }

    public UserDto getUser() {
        return user;
    }

    public void setUser(UserDto user) {
        this.user = user;
    }
}
