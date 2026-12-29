
package de.fhdo.PlanTogether.dto.eventparticipant;

import de.fhdo.PlanTogether.entities.eventparticipant.AttendanceStatus;
import java.util.UUID;

public class EventParticipantDto {

    private UUID id;
    private UUID eventId;
    private UUID userId;
    private AttendanceStatus status;

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getEventId() {
        return eventId;
    }

    public void setEventId(UUID eventId) {
        this.eventId = eventId;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public AttendanceStatus getStatus() {
        return status;
    }

    public void setStatus(AttendanceStatus status) {
        this.status = status;
    }
}
