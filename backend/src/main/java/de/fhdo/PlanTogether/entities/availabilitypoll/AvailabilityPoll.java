package de.fhdo.PlanTogether.entities.availabilitypoll;

import de.fhdo.PlanTogether.entities.event.Event;
import jakarta.persistence.*;

import java.time.LocalTime;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
public class AvailabilityPoll {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private LocalTime startTime;
    private LocalTime endTime;
    private String timeZoneId;

    @OneToOne
    @JoinColumn(unique = true)
    private Event event;

    @OneToMany(mappedBy = "poll", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("day ASC")
    private Set<PollDate> pollDates = new HashSet<>();

    public AvailabilityPoll() {}

    public AvailabilityPoll(LocalTime startTime, LocalTime endTime, String timeZoneId, Event event, Set<PollDate> pollDates) {
        this.startTime = startTime;
        this.endTime = endTime;
        this.timeZoneId = timeZoneId;
        this.event = event;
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

    public Event getEvent() {
        return event;
    }

    public void setEvent(Event event) {
        this.event = event;
    }

    public Set<PollDate> getPollDates() {
        return pollDates;
    }

    public void setPollDates(Set<PollDate> pollDates) {
        this.pollDates = pollDates;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AvailabilityPoll other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
