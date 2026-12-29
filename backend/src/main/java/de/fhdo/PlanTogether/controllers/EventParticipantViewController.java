
package de.fhdo.PlanTogether.controllers;

import de.fhdo.PlanTogether.dto.event.EventDto;
import de.fhdo.PlanTogether.dto.group.GroupDto;
import de.fhdo.PlanTogether.dto.eventparticipant.EventParticipantDto;
import de.fhdo.PlanTogether.dto.user.UserDto;
import de.fhdo.PlanTogether.exceptions.ResourceNotFoundException;
import de.fhdo.PlanTogether.services.event.EventService;
import de.fhdo.PlanTogether.services.group.GroupService;
import de.fhdo.PlanTogether.services.eventparticipant.EventParticipantService;
import de.fhdo.PlanTogether.services.user.UserService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/events/{eventId}/participants")
public class EventParticipantViewController {

    private final EventParticipantService participantService;
    private final EventService eventService;
    private final GroupService groupService;
    private final UserService userService;

    public EventParticipantViewController(
            EventParticipantService participantService,
            EventService eventService,
            GroupService groupService,
            UserService userService) {

        this.participantService = participantService;
        this.eventService = eventService;
        this.groupService = groupService;
        this.userService = userService;
    }

    // Display the participants page
    @GetMapping
    public String showParticipants(
            @PathVariable("eventId") UUID eventId,
            Model model) {

        EventDto event = eventService.getEvent(eventId);

        GroupDto group =
                groupService.getGroup(event.getGroupId());

        List<EventParticipantDto> participants =
                participantService.getParticipantsByEvent(eventId);

        Set<UUID> invitedUserIds = participants.stream()
                .map(EventParticipantDto::getUserId)
                .collect(Collectors.toSet());

        List<UserDto> availableUsers = userService.getAllUsers()
                .stream()
                .filter(user -> !invitedUserIds.contains(user.getId()))
                .toList();

        model.addAttribute("event", event);
        model.addAttribute("group", group);
        model.addAttribute("participants", participants);
        model.addAttribute("availableUsers", availableUsers);

        return "event-participants";
    }

    // Process a new invitation
    @PostMapping
    public String inviteParticipant(
            @PathVariable("eventId") UUID eventId,
            @RequestParam("userId") UUID userId,
            RedirectAttributes redirectAttributes) {

        try {
            participantService.inviteParticipant(eventId, userId);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Participant invited successfully.");

        } catch (IllegalArgumentException |
                 IllegalStateException |
                 ResourceNotFoundException exception) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    exception.getMessage());
        }

        redirectAttributes.addAttribute("eventId", eventId);

        return "redirect:/events/{eventId}/participants";
    }
}
