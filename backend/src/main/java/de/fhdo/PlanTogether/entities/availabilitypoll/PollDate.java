package de.fhdo.PlanTogether.entities.availabilitypoll;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
public class PollDate {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "poll_day")
    private LocalDate day;

    @ManyToOne(fetch = FetchType.LAZY)
    private AvailabilityPoll  poll;

    @OneToMany(mappedBy = "pollDate", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("startTime ASC")
    private Set<AvailabilityMark> availabilityMarks = new HashSet<>();

    public PollDate () {}

    public PollDate(LocalDate day, AvailabilityPoll poll) {
        this.day = day;
        this.poll = poll;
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

    public AvailabilityPoll getPoll() {
        return poll;
    }

    public void setPoll(AvailabilityPoll poll) {
        this.poll = poll;
    }

    public Set<AvailabilityMark> getAvailabilityMarks() {
        return availabilityMarks;
    }

    public void setAvailabilityMarks(Set<AvailabilityMark> availabilityMarks) {
        this.availabilityMarks = availabilityMarks;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PollDate other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
