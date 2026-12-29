package de.fhdo.PlanTogether.controllers.rest;

import de.fhdo.PlanTogether.dto.group.CreateGroupRequest;
import de.fhdo.PlanTogether.dto.group.GroupDto;
import de.fhdo.PlanTogether.dto.group.UpdateGroupRequest;
import de.fhdo.PlanTogether.services.group.GroupService;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(value = "/api/groups", produces = {
        MediaType.APPLICATION_JSON_VALUE,
        MediaType.APPLICATION_XML_VALUE
})
public class GroupRestController {

    private final GroupService groupService;

    // Constructor injection
    public GroupRestController(GroupService groupService) {
        this.groupService = groupService;
    }

    // 1. Retrieve all groups
    @GetMapping
    public List<GroupDto> getAllGroups() {

        return groupService.getAllGroups();
    }

    // 2. Retrieve a single group
    @GetMapping("/{groupId}")
    public GroupDto getGroup(
            @PathVariable("groupId") UUID groupId) {

        return groupService.getGroup(groupId);
    }

    // 3. Create a new group
    @PostMapping(consumes = {
            MediaType.APPLICATION_JSON_VALUE,
            MediaType.APPLICATION_XML_VALUE
    })
    public ResponseEntity<GroupDto> createGroup(
            @RequestBody CreateGroupRequest request) {

        GroupDto createdGroup = groupService.createGroup(
                request.name(),
                request.description());

        URI location = URI.create(
                "/api/groups/" + createdGroup.getId());

        return ResponseEntity
                .created(location)
                .body(createdGroup);
    }

    // 4. Update an existing group
    @PutMapping(value = "/{groupId}", consumes = {
            MediaType.APPLICATION_JSON_VALUE,
            MediaType.APPLICATION_XML_VALUE
    })
    public ResponseEntity<GroupDto> updateGroup(
            @PathVariable("groupId") UUID groupId,
            @RequestBody UpdateGroupRequest request) {

        GroupDto updatedGroup = groupService.updateGroup(
                groupId,
                request.name(),
                request.description());

        return ResponseEntity.ok(updatedGroup);
    }
}