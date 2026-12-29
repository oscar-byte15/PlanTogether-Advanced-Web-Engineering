
package de.fhdo.PlanTogether.services.group;

import de.fhdo.PlanTogether.converters.GroupMapper;
import de.fhdo.PlanTogether.dto.group.GroupDto;
import de.fhdo.PlanTogether.entities.group.Group;
import de.fhdo.PlanTogether.repositories.GroupRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.EmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

import de.fhdo.PlanTogether.exceptions.ResourceNotFoundException;

class GroupServiceTest {

    private GroupRepository groupRepository;
    private GroupService groupService;

    @BeforeEach
    void setUp() {

        groupRepository = mock(GroupRepository.class);

        GroupMapper groupMapper = new GroupMapper();

        groupService = new GroupService(
                groupRepository, groupMapper);
    }

    @Test
    void shouldCreateGroup() {

        when(groupRepository.save(any(Group.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        GroupDto result = groupService.createGroup(
                "Study Group",
                "Group for studying");

        assertNotNull(result);
        assertEquals("Study Group", result.getName());
        assertEquals("Group for studying",
                result.getDescription());

        verify(groupRepository).save(any(Group.class));
    }

    @Test
    void shouldUpdateGroup() {

        UUID groupId = UUID.randomUUID();

        Group existingGroup = new Group(
                "Old Group",
                "Old description");

        when(groupRepository.findById(groupId))
                .thenReturn(Optional.of(existingGroup));

        when(groupRepository.save(any(Group.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        GroupDto result = groupService.updateGroup(
                groupId,
                "Updated Group",
                "Updated description");

        assertEquals("Updated Group", result.getName());
        assertEquals("Updated description",
                result.getDescription());

        verify(groupRepository).save(existingGroup);
    }

    @ParameterizedTest
    @NullSource
    @EmptySource
    @ValueSource(strings = { "   ", "\t", "\n" })
    void shouldRejectInvalidGroupName(String invalidName) {

            // Act and Assert
            IllegalArgumentException exception = assertThrows(
                            IllegalArgumentException.class,
                            () -> groupService.createGroup(
                                            invalidName,
                                            "Description"));

            assertEquals(
                            "Group name cannot be empty",
                            exception.getMessage());

            verifyNoInteractions(groupRepository);
    }

    @Test
    void shouldRejectNullGroupId() {

            // Act and Assert
            IllegalArgumentException exception = assertThrows(
                            IllegalArgumentException.class,
                            () -> groupService.getGroup(null));

            assertEquals("Group ID is required",
                            exception.getMessage());

            verifyNoInteractions(groupRepository);
    }

    @Test
    void shouldGetExistingGroup() {

            // Arrange
            UUID groupId = UUID.randomUUID();

            Group group = new Group(
                            "Study Group",
                            "University group");

            when(groupRepository.findById(groupId))
                            .thenReturn(Optional.of(group));

            // Act
            GroupDto result = groupService.getGroup(groupId);

            // Assert
            assertNotNull(result);
            assertEquals("Study Group", result.getName());
            assertEquals("University group", result.getDescription());

            verify(groupRepository).findById(groupId);
            verify(groupRepository, never()).save(any(Group.class));
    }

    @Test
    void shouldRejectNonExistingGroup() {

            // Arrange
            UUID groupId = UUID.randomUUID();

            when(groupRepository.findById(groupId))
                            .thenReturn(Optional.empty());

            // Act and Assert
            ResourceNotFoundException exception = assertThrows(
                            ResourceNotFoundException.class,
                            () -> groupService.getGroup(groupId));

            assertEquals(
                            "Group not found: " + groupId,
                            exception.getMessage());

            verify(groupRepository).findById(groupId);
            verify(groupRepository, never()).save(any(Group.class));
    }

    @Test
    void shouldRejectGroupDescriptionExceeding2000Characters() {

            // Arrange
            String description = "a".repeat(2001);

            // Act and Assert
            IllegalArgumentException exception = assertThrows(
                            IllegalArgumentException.class,
                            () -> groupService.createGroup(
                                            "Study Group",
                                            description));

            assertEquals(
                            "Group description must not exceed 2000 characters",
                            exception.getMessage());

            verifyNoInteractions(groupRepository);
    }

    @Test
    void shouldAcceptGroupDescriptionWithExactly2000Characters() {

            // Arrange
            String description = "a".repeat(2000);

            when(groupRepository.save(any(Group.class)))
                            .thenAnswer(invocation -> invocation.getArgument(0));

            // Act
            GroupDto result = groupService.createGroup(
                            "Study Group",
                            description);

            // Assert
            assertNotNull(result);
            assertEquals("Study Group", result.getName());
            assertEquals(description, result.getDescription());

            verify(groupRepository).save(any(Group.class));
    }

    @Test
    void shouldCreateGroupWithoutDescription() {

            // Arrange
            when(groupRepository.save(any(Group.class)))
                            .thenAnswer(invocation -> invocation.getArgument(0));

            // Act
            GroupDto result = groupService.createGroup(
                            "Study Group",
                            null);

            // Assert
            assertNotNull(result);
            assertEquals("Study Group", result.getName());
            assertNull(result.getDescription());

            verify(groupRepository).save(any(Group.class));
    }

    @Test
    void shouldRejectUpdatingGroupWithTooLongDescription() {

            // Arrange
            UUID groupId = UUID.randomUUID();

            Group existingGroup = new Group(
                            "Study Group",
                            "University group");

            when(groupRepository.findById(groupId))
                            .thenReturn(Optional.of(existingGroup));

            String invalidDescription = "a".repeat(2001);

            // Act and Assert
            IllegalArgumentException exception = assertThrows(
                            IllegalArgumentException.class,
                            () -> groupService.updateGroup(
                                            groupId,
                                            "Advanced Study Group",
                                            invalidDescription));

            assertEquals(
                            "Group description must not exceed 2000 characters",
                            exception.getMessage());

            // Verify that the original group remains unchanged
            assertEquals("Study Group", existingGroup.getName());
            assertEquals("University group",
                            existingGroup.getDescription());

            verify(groupRepository).findById(groupId);

            verify(groupRepository, never())
                            .save(any(Group.class));
    }

    @Test
    void shouldAcceptGroupNameWithExactly150Characters() {

            // Arrange
            String name = "a".repeat(150);

            when(groupRepository.save(any(Group.class)))
                            .thenAnswer(invocation -> invocation.getArgument(0));

            // Act
            GroupDto result = groupService.createGroup(
                            name,
                            "University group");

            // Assert
            assertNotNull(result);
            assertEquals(name, result.getName());

            verify(groupRepository).save(any(Group.class));
    }

    @Test
    void shouldRejectGroupNameExceeding150Characters() {

            // Arrange
            String name = "a".repeat(151);

            // Act and Assert
            IllegalArgumentException exception = assertThrows(
                            IllegalArgumentException.class,
                            () -> groupService.createGroup(
                                            name,
                                            "University group"));

            assertEquals(
                            "Group name must not exceed 150 characters",
                            exception.getMessage());

            verifyNoInteractions(groupRepository);
    }

    @Test
void shouldTrimGroupNameBeforeSaving() {

    // Arrange
    String name = "   Study Group   ";

    when(groupRepository.save(any(Group.class)))
            .thenAnswer(invocation ->
                    invocation.getArgument(0));

    // Act
    GroupDto result = groupService.createGroup(
            name,
            "University group");

    // Assert
    assertNotNull(result);
    assertEquals("Study Group", result.getName());

    verify(groupRepository).save(
            argThat(group ->
                    "Study Group".equals(group.getName())));
}
}
