
package de.fhdo.PlanTogether.controllers;

import de.fhdo.PlanTogether.dto.event.EventDto;
import de.fhdo.PlanTogether.dto.group.GroupDto;
import de.fhdo.PlanTogether.services.event.EventService;
import de.fhdo.PlanTogether.services.group.GroupService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Controller
public class EventViewController {

    private final EventService eventService;
    private final GroupService groupService;

    public EventViewController(
            EventService eventService,
            GroupService groupService) {

        this.eventService = eventService;
        this.groupService = groupService;
    }

    @GetMapping("/events")
    public String showMyEvents(Model model) {

        // Get events from the business logic layer.
        // Sort by start date; events without dates appear last.
        List<EventDto> events = eventService.getAllEvents()
                .stream()
                .sorted(Comparator.comparing(
                        EventDto::getStartDate,
                        Comparator.nullsLast(
                                Comparator.naturalOrder())))
                .toList();

        // Get groups to display their names next to events.
        List<GroupDto> groups = groupService.getAllGroups();

        Map<UUID, String> groupNames = groups.stream()
                .collect(Collectors.toMap(
                        GroupDto::getId,
                        GroupDto::getName));

        // Pass information to the Thymeleaf template.
        model.addAttribute("events", events);
        model.addAttribute("groups", groups);
        model.addAttribute("groupNames", groupNames);
        model.addAttribute("today", LocalDate.now());

        // Loads templates/my-events.html.
        return "my-events";
    }
}
