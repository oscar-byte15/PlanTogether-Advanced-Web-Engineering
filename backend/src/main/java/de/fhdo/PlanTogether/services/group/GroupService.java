
package de.fhdo.PlanTogether.services.group;

import de.fhdo.PlanTogether.converters.GroupMapper;
import de.fhdo.PlanTogether.dto.group.GroupDto;
import de.fhdo.PlanTogether.entities.group.Group;
import de.fhdo.PlanTogether.exceptions.ResourceNotFoundException;
import de.fhdo.PlanTogether.repositories.GroupRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.StreamSupport;

@Service
public class GroupService {

    private final GroupRepository groupRepository;
    private final GroupMapper groupMapper;

    // Constructor injection
    public GroupService(
            GroupRepository groupRepository,
            GroupMapper groupMapper) {

        this.groupRepository = groupRepository;
        this.groupMapper = groupMapper;
    }

    // 1. Create a new group
    @Transactional
    public GroupDto createGroup(
            String name,
            String description) {

        String validatedName = validateName(name);
        String validatedDescription = validateDescription(description);

        Group group = new Group(
                validatedName,
                validatedDescription);

        Group savedGroup = groupRepository.save(group);

        return groupMapper.groupToDto(savedGroup);
    }

    // 2. View one group
    @Transactional(readOnly = true)
    public GroupDto getGroup(UUID groupId) {

        Group group = findGroup(groupId);

        return groupMapper.groupToDto(group);
    }

    // 3. View all groups
    @Transactional(readOnly = true)
    public List<GroupDto> getAllGroups() {

        return StreamSupport.stream(
                    groupRepository.findAll().spliterator(),
                    false)
                .map(groupMapper::groupToDto)
                .toList();
    }

    // 4. Edit an existing group
    @Transactional
    public GroupDto updateGroup(
            UUID groupId,
            String name,
            String description) {

        Group group = findGroup(groupId);

        String validatedName = validateName(name);
        String validatedDescription = validateDescription(description);

        group.setName(validatedName);
        group.setDescription(validatedDescription);

        Group updatedGroup = groupRepository.save(group);

        return groupMapper.groupToDto(updatedGroup);
    }

    // Helper: Find group by ID
    private Group findGroup(UUID groupId) {

        if (groupId == null) {
            throw new IllegalArgumentException(
                    "Group ID is required");
        }

        return groupRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Group", groupId));
    }

    // Helper: Validate the group name
    private String validateName(String name) {

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Group name cannot be empty");
        }

        String cleanedName = name.trim();

        if (cleanedName.length() > 150) {
            throw new IllegalArgumentException(
                    "Group name must not exceed 150 characters");
        }

        return cleanedName;
    }

    // Helper: Validate the group description
    private String validateDescription(String description) {

        if (description == null) {
            return null;
        }

        if (description.length() > 2000) {
            throw new IllegalArgumentException(
                    "Group description must not exceed 2000 characters");
        }

        return description;
    }
}
