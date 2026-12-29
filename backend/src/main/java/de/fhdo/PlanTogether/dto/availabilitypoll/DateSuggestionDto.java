package de.fhdo.PlanTogether.dto.availabilitypoll;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

public class DateSuggestionDto {
    private LocalDateTime start;
    private LocalDateTime end;
    private String timeZoneId;
    private Set<UUID> userIds;

    public DateSuggestionDto() {
    }

    public DateSuggestionDto(LocalDateTime start, LocalDateTime end, String timeZoneId, Set<UUID> userIds) {
        this.start = start;
        this.end = end;
        this.timeZoneId = timeZoneId;
        this.userIds = userIds;
    }

    public LocalDateTime getStart() {
        return start;
    }

    public void setStart(LocalDateTime start) {
        this.start = start;
    }

    public LocalDateTime getEnd() {
        return end;
    }

    public void setEnd(LocalDateTime end) {
        this.end = end;
    }

    public String getTimeZoneId() {
        return timeZoneId;
    }

    public void setTimeZoneId(String timeZoneId) {
        this.timeZoneId = timeZoneId;
    }

    public Set<UUID> getUserIds() {
        return userIds;
    }

    public void setUserIds(Set<UUID> userIds) {
        this.userIds = userIds;
    }

    public int getAvailableCount() {
        return userIds == null ? 0 : userIds.size();
    }
}