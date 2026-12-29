
package de.fhdo.PlanTogether.services.eventparticipant;

import de.fhdo.PlanTogether.converters.EventParticipantMapper;
import de.fhdo.PlanTogether.dto.eventparticipant.EventParticipantDto;
import de.fhdo.PlanTogether.entities.event.Event;
import de.fhdo.PlanTogether.entities.user.User;
import de.fhdo.PlanTogether.entities.eventparticipant.EventParticipant;
import de.fhdo.PlanTogether.entities.eventparticipant.AttendanceStatus;
import de.fhdo.PlanTogether.exceptions.ResourceNotFoundException;
import de.fhdo.PlanTogether.repositories.EventRepository;
import de.fhdo.PlanTogether.repositories.UserRepository;
import de.fhdo.PlanTogether.repositories.EventParticipantRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class EventParticipantService {

    private final EventParticipantRepository participantRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final EventParticipantMapper mapper;

    // Constructor injection
    public EventParticipantService(
            EventParticipantRepository participantRepository,
            EventRepository eventRepository,
            UserRepository userRepository,
            EventParticipantMapper mapper) {

        this.participantRepository = participantRepository;
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
        this.mapper = mapper;
    }

    // 1. Invite a participant to an event
    @Transactional
    public EventParticipantDto inviteParticipant(
            UUID eventId, UUID userId) {

        validateIds(eventId, userId);

        // Prevent duplicate invitations
        if (participantRepository
                .findByEventIdAndUserId(eventId, userId)
                .isPresent()) {
            throw new IllegalStateException(
                    "User is already invited to this event");
        }

        Event event = eventRepository.findById(eventId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Event", eventId));

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User", userId));

        EventParticipant participant =
                new EventParticipant(event, user);

        // New invitations start as PENDING
        EventParticipant saved =
                participantRepository.save(participant);

        return mapper.toDto(saved);
    }

    // 2. Accept an invitation
    @Transactional
    public EventParticipantDto acceptInvitation(
            UUID eventId, UUID userId) {

        EventParticipant participant =
                findParticipant(eventId, userId);

        requirePending(participant);

        participant.setStatus(AttendanceStatus.CONFIRMED);

        return mapper.toDto(
                participantRepository.save(participant));
    }

    // 3. Decline an invitation
    @Transactional
    public EventParticipantDto declineInvitation(
            UUID eventId, UUID userId) {

        EventParticipant participant =
                findParticipant(eventId, userId);

        requirePending(participant);

        participant.setStatus(AttendanceStatus.DECLINED);

        return mapper.toDto(
                participantRepository.save(participant));
    }

    // 4. View all participants of an event
    @Transactional(readOnly = true)
    public List<EventParticipantDto> getParticipantsByEvent(
            UUID eventId) {

        if (eventId == null) {
            throw new IllegalArgumentException(
                    "Event ID cannot be null");
        }

        if (!eventRepository.existsById(eventId)) {
            throw new ResourceNotFoundException("Event", eventId);
        }

        return participantRepository.findByEventId(eventId)
                .stream()
                .map(mapper::toDto)
                .toList();
    }

    // Helper: Find an existing participation record
    private EventParticipant findParticipant(
            UUID eventId, UUID userId) {

        validateIds(eventId, userId);

        return participantRepository
                .findByEventIdAndUserId(eventId, userId)
                .orElseThrow(() ->
                         new ResourceNotFoundException(
                                "Invitation for event " + eventId + " and user", userId));
    }

    // Helper: Validate input IDs
    private void validateIds(UUID eventId, UUID userId) {
        if (eventId == null || userId == null) {
            throw new IllegalArgumentException(
                    "Event ID and User ID are required");
        }
    }

    // Helper: An invitation may be answered only once
    private void requirePending(EventParticipant participant) {
        if (participant.getStatus() != AttendanceStatus.PENDING) {
            throw new IllegalStateException(
                    "Invitation has already been answered");
        }
    }

        @Transactional(readOnly = true)
        public List<EventParticipantDto> getInvitationsByUser(UUID userId) {

        if (userId == null) {
                throw new IllegalArgumentException(
                        "User ID cannot be null");
        }

        if (!userRepository.existsById(userId)) {
                throw new ResourceNotFoundException("User", userId);
        }

        return participantRepository.findByUserId(userId)
                .stream()
                .map(mapper::toDto)
                .toList();
        }

}
