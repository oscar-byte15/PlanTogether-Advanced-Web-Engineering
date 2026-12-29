
package de.fhdo.PlanTogether.entities.eventparticipant;

import de.fhdo.PlanTogether.entities.event.Event;
import de.fhdo.PlanTogether.entities.user.User;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(
    name = "event_participants",
    uniqueConstraints = @UniqueConstraint(
        columnNames = {"event_id", "user_id"}
    )
)
public class EventParticipant {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AttendanceStatus status = AttendanceStatus.PENDING;

    protected EventParticipant() {
        // Required by JPA
    }

    public EventParticipant(Event event, User user) {
        this.event = event;
        this.user = user;
    }

    public UUID getId() {
        return id;
    }

    public Event getEvent() {
        return event;
    }

    public User getUser() {
        return user;
    }

    public AttendanceStatus getStatus() {
        return status;
    }

    public void setStatus(AttendanceStatus status) {
        if (status == null) {
            throw new IllegalArgumentException(
                "Attendance status cannot be null"
            );
        }
        this.status = status;
    }
}
