package de.fhdo.PlanTogether.controllers.graphql;

import de.fhdo.PlanTogether.dto.event.EventDto;
import de.fhdo.PlanTogether.dto.group.CreateGroupRequest;
import de.fhdo.PlanTogether.dto.group.GroupDto;
import de.fhdo.PlanTogether.dto.group.UpdateGroupRequest;
import de.fhdo.PlanTogether.services.event.EventService;
import de.fhdo.PlanTogether.services.group.GroupService;

import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

import java.util.List;
import java.util.UUID;

@Controller
public class GroupGraphQlController {

    private final GroupService groupService;
    private final EventService eventService;

    // Constructor injection
    public GroupGraphQlController(
            GroupService groupService,
            EventService eventService) {

        this.groupService = groupService;
        this.eventService = eventService;
    }

    // 1. Retrieve an individual group by its ID
    @QueryMapping
    public GroupDto getGroup(
            @Argument("groupId") UUID groupId) {

        return groupService.getGroup(groupId);
    }

    // 2. Retrieve all groups
    @QueryMapping
    public List<GroupDto> getGroups() {

        return groupService.getAllGroups();
    }

    // 3. Retrieve paginated events belonging to a group
    @SchemaMapping(typeName = "Group", field = "events")
    public List<EventDto> groupEvents(
            GroupDto group,
            @Argument("page") int page,
            @Argument("size") int size) {

        return eventService.getEventsByGroup(
                group.getId(),
                page,
                size);
    }

    // 4. Retrieve the group associated with an event
    @SchemaMapping(typeName = "Event", field = "group")
    public GroupDto eventGroup(EventDto event) {

        return groupService.getGroup(event.getGroupId());
    }

    // 5. Create a new group
    @MutationMapping
    public GroupDto createGroup(
            @Argument("input") CreateGroupRequest input) {

        return groupService.createGroup(
                input.name(),
                input.description());
    }

    // 6. Fully update an existing group
    @MutationMapping
    public GroupDto updateGroup(
            @Argument("groupId") UUID groupId,
            @Argument("input") UpdateGroupRequest input) {

        return groupService.updateGroup(
                groupId,
                input.name(),
                input.description());
    }
}