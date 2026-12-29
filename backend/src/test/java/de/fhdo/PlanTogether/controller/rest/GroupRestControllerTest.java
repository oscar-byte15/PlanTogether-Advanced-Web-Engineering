package de.fhdo.PlanTogether.controller.rest;

import de.fhdo.PlanTogether.controllers.rest.GroupRestController;
import de.fhdo.PlanTogether.dto.group.GroupDto;
import de.fhdo.PlanTogether.exceptions.ResourceNotFoundException;
import de.fhdo.PlanTogether.services.group.GroupService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(GroupRestController.class)
class GroupRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GroupService groupService;

    private UUID groupId;
    private GroupDto group;

    private static final String GROUPS_URL = "/api/groups";

    private static final String GROUP_URL = "/api/groups/{groupId}";

    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 12, 24, 10, 30);

    // Shared test data
    @BeforeEach
    void setUp() {

        groupId = UUID.randomUUID();

        group = createTestGroup(
                groupId,
                "Study Group",
                "University study group");
    }

    // 1. Retrieve all groups as JSON
    @Test
    void shouldReturnAllGroupsAsJson() throws Exception {

        // Arrange
        GroupDto secondGroup = createTestGroup(
                UUID.randomUUID(),
                "Walking Bugs",
                "University walking group");

        when(groupService.getAllGroups())
                .thenReturn(List.of(group, secondGroup));

        // Act and Assert
        mockMvc.perform(get(GROUPS_URL)
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id")
                        .value(groupId.toString()))
                .andExpect(jsonPath("$[0].name")
                        .value("Study Group"))
                .andExpect(jsonPath("$[0].description")
                        .value("University study group"))
                .andExpect(jsonPath("$[1].id")
                        .value(secondGroup.getId().toString()))
                .andExpect(jsonPath("$[1].name")
                        .value("Walking Bugs"))
                .andExpect(jsonPath("$[1].description")
                        .value("University walking group"));

        verify(groupService).getAllGroups();

        verifyNoMoreInteractions(groupService);
    }

    // 2. Retrieve all groups as XML
    @Test
    void shouldReturnAllGroupsAsXml() throws Exception {

        // Arrange
        GroupDto secondGroup = createTestGroup(
                UUID.randomUUID(),
                "ByteSquad",
                "Software engineering group");

        when(groupService.getAllGroups())
                .thenReturn(List.of(group, secondGroup));

        // Act and Assert
        mockMvc.perform(get(GROUPS_URL)
                .accept(MediaType.APPLICATION_XML))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_XML))
                .andExpect(xpath("/List/item")
                        .nodeCount(2))
                .andExpect(xpath("/List/item[1]/id")
                        .string(groupId.toString()))
                .andExpect(xpath("/List/item[1]/name")
                        .string("Study Group"))
                .andExpect(xpath("/List/item[1]/description")
                        .string("University study group"))
                .andExpect(xpath("/List/item[2]/name")
                        .string("ByteSquad"));

        verify(groupService).getAllGroups();

        verifyNoMoreInteractions(groupService);
    }

    // 3. Retrieve an empty group collection
    @Test
    void shouldReturnEmptyGroupList() throws Exception {

        // Arrange
        when(groupService.getAllGroups())
                .thenReturn(List.of());

        // Act and Assert
        mockMvc.perform(get(GROUPS_URL)
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty())
                .andExpect(jsonPath("$.length()").value(0));

        verify(groupService).getAllGroups();

        verifyNoMoreInteractions(groupService);
    }

    // 4. Retrieve an individual group as JSON
    @Test
    void shouldReturnExistingGroupAsJson() throws Exception {

        // Arrange
        when(groupService.getGroup(groupId))
                .thenReturn(group);

        // Act and Assert
        mockMvc.perform(get(GROUP_URL, groupId)
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id")
                        .value(groupId.toString()))
                .andExpect(jsonPath("$.name")
                        .value("Study Group"))
                .andExpect(jsonPath("$.description")
                        .value("University study group"))
                .andExpect(jsonPath("$.createdAt")
                        .value("2026-12-24T10:30:00"));

        verify(groupService).getGroup(groupId);

        verifyNoMoreInteractions(groupService);
    }

    // 5. Retrieve an individual group as XML
    @Test
    void shouldReturnExistingGroupAsXml() throws Exception {

        // Arrange
        when(groupService.getGroup(groupId))
                .thenReturn(group);

        // Act and Assert
        mockMvc.perform(get(GROUP_URL, groupId)
                .accept(MediaType.APPLICATION_XML))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_XML))
                .andExpect(xpath("/GroupDto/id")
                        .string(groupId.toString()))
                .andExpect(xpath("/GroupDto/name")
                        .string("Study Group"))
                .andExpect(xpath("/GroupDto/description")
                        .string("University study group"))
                .andExpect(xpath("/GroupDto/createdAt")
                        .string("2026-12-24T10:30:00"));

        verify(groupService).getGroup(groupId);

        verifyNoMoreInteractions(groupService);
    }

    // 6. Retrieve a group without a description
    @Test
    void shouldReturnGroupWithoutDescription() throws Exception {

        // Arrange
        group.setDescription(null);

        when(groupService.getGroup(groupId))
                .thenReturn(group);

        // Act and Assert
        mockMvc.perform(get(GROUP_URL, groupId)
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id")
                        .value(groupId.toString()))
                .andExpect(jsonPath("$.name")
                        .value("Study Group"))
                .andExpect(jsonPath("$.description").isEmpty())
                .andExpect(jsonPath("$.createdAt").exists());

        verify(groupService).getGroup(groupId);

        verifyNoMoreInteractions(groupService);
    }

    // 7. Reject retrieval of a nonexistent group
    @Test
    void shouldReturnNotFoundForMissingGroup() throws Exception {

        // Arrange
        when(groupService.getGroup(groupId))
                .thenThrow(new ResourceNotFoundException(
                        "Group", groupId));

        // Act and Assert
        mockMvc.perform(get(GROUP_URL, groupId)
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status")
                        .value(404))
                .andExpect(jsonPath("$.title")
                        .value("Not Found"))
                .andExpect(jsonPath("$.detail")
                        .value("Group not found: " + groupId));

        verify(groupService).getGroup(groupId);

        verifyNoMoreInteractions(groupService);
    }

    // 8. Reject an invalid group UUID
    @Test
    void shouldRejectInvalidGroupId() throws Exception {

        // Act and Assert
        mockMvc.perform(get(GROUP_URL, "abc")
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(groupService);
    }

    // 9. Reject unsupported group collection response format
    @Test
    void shouldRejectUnsupportedGroupCollectionFormat()
            throws Exception {

        // Act and Assert
        mockMvc.perform(get(GROUPS_URL)
                .accept(MediaType.TEXT_PLAIN))
                .andExpect(status().isNotAcceptable());

        verifyNoInteractions(groupService);
    }

    // 10. Reject unsupported individual group response format
    @Test
    void shouldRejectUnsupportedIndividualGroupFormat()
            throws Exception {

        // Act and Assert
        mockMvc.perform(get(GROUP_URL, groupId)
                .accept(MediaType.TEXT_PLAIN))
                .andExpect(status().isNotAcceptable());

        verifyNoInteractions(groupService);
    }

    // Helper: Create a group DTO for testing
    private GroupDto createTestGroup(
            UUID id,
            String name,
            String description) {

        GroupDto testGroup = new GroupDto();

        testGroup.setId(id);
        testGroup.setName(name);
        testGroup.setDescription(description);
        testGroup.setCreatedAt(CREATED_AT);

        return testGroup;
    }
}