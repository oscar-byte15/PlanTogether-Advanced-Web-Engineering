package de.fhdo.PlanTogether.services.event;

import de.fhdo.PlanTogether.converters.EventMapper;
import de.fhdo.PlanTogether.dto.event.EventDto;
import de.fhdo.PlanTogether.entities.event.Event;
import de.fhdo.PlanTogether.entities.event.EventStatus;
import de.fhdo.PlanTogether.entities.group.Group;
import de.fhdo.PlanTogether.exceptions.ResourceNotFoundException;
import de.fhdo.PlanTogether.repositories.EventRepository;
import de.fhdo.PlanTogether.repositories.GroupRepository;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.StreamSupport;

@Service
public class EventService {

    private final EventRepository eventRepository;
    private final GroupRepository groupRepository;
    private final EventMapper eventMapper;

    // Constructor injection
    public EventService(
            EventRepository eventRepository,
            GroupRepository groupRepository,
            EventMapper eventMapper) {

        this.eventRepository = eventRepository;
        this.groupRepository = groupRepository;
        this.eventMapper = eventMapper;
    }

    // 1. Create an event
    @Transactional
    public EventDto createEvent(
            UUID groupId,
            String title,
            String description,
            String location,
            LocalDateTime startDate,
            LocalDateTime endDate) {

        Group group = findGroup(groupId);

        validateDates(startDate, endDate);

        String validatedTitle = validateTitle(title);
        String validatedDescription = validateDescription(description);
        String validatedLocation = validateLocation(location);

        Event event = new Event();

        event.setTitle(validatedTitle);
        event.setDescription(validatedDescription);
        event.setLocation(validatedLocation);
        event.setStartDate(startDate);
        event.setEndDate(endDate);
        event.setGroup(group);

        Event savedEvent = eventRepository.save(event);

        return eventMapper.eventToDto(savedEvent);
    }

    // 2. View one event
    @Transactional(readOnly = true)
    public EventDto getEvent(UUID eventId) {

        Event event = findEvent(eventId);

        return eventMapper.eventToDto(event);
    }

    // 3. View all events
    @Transactional(readOnly = true)
    public List<EventDto> getAllEvents() {

        return StreamSupport.stream(
                eventRepository.findAll().spliterator(),
                false)
                .map(eventMapper::eventToDto)
                .toList();
    }

    // 4. View events belonging to one group
    @Transactional(readOnly = true)
    public List<EventDto> getEventsByGroup(UUID groupId) {

        findGroup(groupId);

        return eventRepository.findByGroupId(groupId)
                .stream()
                .map(eventMapper::eventToDto)
                .toList();
    }

    // 4a. View a paginated subset of events belonging to one group
    @Transactional(readOnly = true)
    public List<EventDto> getEventsByGroup(
            UUID groupId,
            int page,
            int size) {

        // Validate the requested page number.
        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page number must be zero or greater");
        }

        // Restrict the number of events returned per page.
        if (size < 1 || size > 50) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 50");
        }

        // Prevent offsets beyond the range supported by JPA.
        if ((long) page * size > Integer.MAX_VALUE) {
            throw new IllegalArgumentException(
                    "Requested page is too large");
        }

        // Verify that the requested group exists.
        findGroup(groupId);

        // Sort by title and use the unique ID to resolve equal titles.
        Sort sort = Sort.by("title", "id").ascending();

        // Create the pagination request.
        Pageable pageable = PageRequest.of(page, size, sort);

        // Retrieve only the requested events from the database.
        return eventRepository.findByGroupId(groupId, pageable)
                .stream()
                .map(eventMapper::eventToDto)
                .toList();
    }

    // 5. View upcoming active events
    @Transactional(readOnly = true)
    public List<EventDto> getUpcomingEvents() {

        LocalDateTime now = LocalDateTime.now();

        return eventRepository
                .findByStatusAndStartDateGreaterThanEqualOrderByStartDateAsc(
                        EventStatus.ACTIVE,
                        now)
                .stream()
                .map(eventMapper::eventToDto)
                .toList();
    }

    // 6. Edit an existing event
    @Transactional
    public EventDto updateEvent(
            UUID eventId,
            String title,
            String description,
            String location,
            LocalDateTime startDate,
            LocalDateTime endDate) {

        Event event = findEvent(eventId);

        if (event.getStatus() == EventStatus.CANCELLED) {
            throw new IllegalStateException(
                    "Cancelled events cannot be edited");
        }

        validateDates(startDate, endDate);

        String validatedTitle = validateTitle(title);
        String validatedDescription = validateDescription(description);
        String validatedLocation = validateLocation(location);

        event.setTitle(validatedTitle);
        event.setDescription(validatedDescription);
        event.setLocation(validatedLocation);
        event.setStartDate(startDate);
        event.setEndDate(endDate);

        Event updatedEvent = eventRepository.save(event);

        return eventMapper.eventToDto(updatedEvent);
    }

    // 7. Cancel an existing event
    @Transactional
    public EventDto cancelEvent(UUID eventId) {

        Event event = findEvent(eventId);

        // If already cancelled, return the unchanged event.
        if (event.getStatus() == EventStatus.CANCELLED) {
            return eventMapper.eventToDto(event);
        }

        // Change the status without deleting the event.
        event.setStatus(EventStatus.CANCELLED);

        Event cancelledEvent = eventRepository.save(event);

        return eventMapper.eventToDto(cancelledEvent);
    }

    // Helper: Find an event or report that it is missing
    private Event findEvent(UUID eventId) {

        if (eventId == null) {
            throw new IllegalArgumentException(
                    "Event ID is required");
        }

        return eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Event", eventId));
    }

    // Helper: Find a group or report that it is missing
    private Group findGroup(UUID groupId) {

        if (groupId == null) {
            throw new IllegalArgumentException(
                    "Group ID is required");
        }

        return groupRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Group", groupId));
    }

    // Helper: Validate the title
    private String validateTitle(String title) {

        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException(
                    "Event title cannot be empty");
        }

        String cleanedTitle = title.trim();

        if (cleanedTitle.length() > 160) {
            throw new IllegalArgumentException(
                    "Event title must not exceed 160 characters");
        }

        return cleanedTitle;
    }

    // Helper: Validate start and end dates
    private void validateDates(
            LocalDateTime startDate,
            LocalDateTime endDate) {

        // The date may remain unset during scheduling.
        if (startDate == null && endDate == null) {
            return;
        }

        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException(
                    "Both start and end dates must be provided");
        }

        if (!endDate.isAfter(startDate)) {
            throw new IllegalArgumentException(
                    "End date must be after start date");
        }
    }

    // Helper: Validate the event description
    private String validateDescription(String description) {

        if (description == null) {
            return null;
        }

        if (description.length() > 2000) {
            throw new IllegalArgumentException(
                    "Event description must not exceed 2000 characters");
        }

        return description;
    }

    // Helper: Validate the event location
    private String validateLocation(String location) {

        if (location == null) {
            return null;
        }

        if (location.length() > 255) {
            throw new IllegalArgumentException(
                    "Event location must not exceed 255 characters");
        }

        return location;
    }
}