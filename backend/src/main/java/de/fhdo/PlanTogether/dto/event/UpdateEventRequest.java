package de.fhdo.PlanTogether.dto.event;

import java.time.LocalDateTime;

public record UpdateEventRequest(
        String title,
        String description,
        String location,
        LocalDateTime startDate,
        LocalDateTime endDate) {
}