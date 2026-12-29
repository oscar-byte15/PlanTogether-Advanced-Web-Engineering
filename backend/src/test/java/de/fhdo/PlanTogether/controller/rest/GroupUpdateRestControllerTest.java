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
import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.xpath;

@WebMvcTest(GroupRestController.class)
class GroupUpdateRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GroupService groupService;

    private UUID groupId;

    private GroupDto updatedGroup;

    private static final String GROUP_URL = "/api/groups/{groupId}";

    private static final String UPDATED_NAME = "Java Study Group";

    private static final String UPDATED_DESCRIPTION = "Preparing for the university exam";

    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 12, 24, 10, 30);

    private static final String JSON_REQUEST = """
            {
                "name": "Java Study Group",
                "description": "Preparing for the university exam"
            }
            """;

    private static final String XML_REQUEST = """
            <UpdateGroupRequest>
                <name>Java Study Group</name>
                <description>Preparing for the university exam</description>
            </UpdateGroupRequest>
            """;

    // Prepare independent test data before every test
    @BeforeEach
    void setUp() {

        groupId = UUID.randomUUID();

        updatedGroup = new GroupDto();

        updatedGroup.setId(groupId);
        updatedGroup.setName(UPDATED_NAME);
        updatedGroup.setDescription(UPDATED_DESCRIPTION);
        updatedGroup.setCreatedAt(CREATED_AT);
    }

    // ============================================================
    // Successful group updates
    // ============================================================

    // 01. Update a group using JSON
    @Test
    void shouldUpdateGroupUsingJson() throws Exception {

        // Arrange
        when(groupService.updateGroup(
                groupId,
                UPDATED_NAME,
                UPDATED_DESCRIPTION))
                .thenReturn(updatedGroup);

        // Act and Assert
        mockMvc.perform(put(GROUP_URL, groupId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(JSON_REQUEST))

                .andExpect(status().isOk())

                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))

                .andExpect(jsonPath("$.id")
                        .value(groupId.toString()))

                .andExpect(jsonPath("$.name")
                        .value(UPDATED_NAME))

                .andExpect(jsonPath("$.description")
                        .value(UPDATED_DESCRIPTION))

                .andExpect(jsonPath("$.createdAt")
                        .value("2026-12-24T10:30:00"));

        verify(groupService).updateGroup(
                groupId,
                UPDATED_NAME,
                UPDATED_DESCRIPTION);
    }

    // 02. Update a group using XML
    @Test
    void shouldUpdateGroupUsingXml() throws Exception {

        // Arrange
        when(groupService.updateGroup(
                groupId,
                UPDATED_NAME,
                UPDATED_DESCRIPTION))
                .thenReturn(updatedGroup);

        // Act and Assert
        mockMvc.perform(put(GROUP_URL, groupId)
                .contentType(MediaType.APPLICATION_XML)
                .accept(MediaType.APPLICATION_XML)
                .content(XML_REQUEST))

                .andExpect(status().isOk())

                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_XML))

                .andExpect(xpath("/GroupDto/id")
                        .string(groupId.toString()))

                .andExpect(xpath("/GroupDto/name")
                        .string(UPDATED_NAME))

                .andExpect(xpath("/GroupDto/description")
                        .string(UPDATED_DESCRIPTION))

                .andExpect(xpath("/GroupDto/createdAt")
                        .string("2026-12-24T10:30:00"));

        verify(groupService).updateGroup(
                groupId,
                UPDATED_NAME,
                UPDATED_DESCRIPTION);
    }

    // 03. Accept JSON input and return XML
    @Test
    void shouldUpdateGroupUsingJsonAndReturnXml()
            throws Exception {

        // Arrange
        when(groupService.updateGroup(
                groupId,
                UPDATED_NAME,
                UPDATED_DESCRIPTION))
                .thenReturn(updatedGroup);

        // Act and Assert
        mockMvc.perform(put(GROUP_URL, groupId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_XML)
                .content(JSON_REQUEST))

                .andExpect(status().isOk())

                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_XML))

                .andExpect(xpath("/GroupDto/id")
                        .string(groupId.toString()))

                .andExpect(xpath("/GroupDto/name")
                        .string(UPDATED_NAME))

                .andExpect(xpath("/GroupDto/description")
                        .string(UPDATED_DESCRIPTION));

        verify(groupService).updateGroup(
                groupId,
                UPDATED_NAME,
                UPDATED_DESCRIPTION);
    }

    // 04. Accept XML input and return JSON
    @Test
    void shouldUpdateGroupUsingXmlAndReturnJson()
            throws Exception {

        // Arrange
        when(groupService.updateGroup(
                groupId,
                UPDATED_NAME,
                UPDATED_DESCRIPTION))
                .thenReturn(updatedGroup);

        // Act and Assert
        mockMvc.perform(put(GROUP_URL, groupId)
                .contentType(MediaType.APPLICATION_XML)
                .accept(MediaType.APPLICATION_JSON)
                .content(XML_REQUEST))

                .andExpect(status().isOk())

                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))

                .andExpect(jsonPath("$.id")
                        .value(groupId.toString()))

                .andExpect(jsonPath("$.name")
                        .value(UPDATED_NAME))

                .andExpect(jsonPath("$.description")
                        .value(UPDATED_DESCRIPTION));

        verify(groupService).updateGroup(
                groupId,
                UPDATED_NAME,
                UPDATED_DESCRIPTION);
    }

    // ============================================================
    // Optional description
    // ============================================================

    // 05. Remove an existing group description using null
    @Test
    void shouldUpdateGroupWithNullDescription()
            throws Exception {

        // Arrange
        String requestBody = """
                {
                    "name": "Java Study Group",
                    "description": null
                }
                """;

        updatedGroup.setDescription(null);

        when(groupService.updateGroup(
                groupId,
                UPDATED_NAME,
                null))
                .thenReturn(updatedGroup);

        // Act and Assert
        mockMvc.perform(put(GROUP_URL, groupId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(requestBody))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.id")
                        .value(groupId.toString()))

                .andExpect(jsonPath("$.name")
                        .value(UPDATED_NAME))

                .andExpect(jsonPath("$.description")
                        .doesNotExist());

        verify(groupService).updateGroup(
                groupId,
                UPDATED_NAME,
                null);
    }

    // 06. Update a group without providing a description
    @Test
    void shouldUpdateGroupWithoutDescription()
            throws Exception {

        // Arrange
        String requestBody = """
                {
                    "name": "Java Study Group"
                }
                """;

        updatedGroup.setDescription(null);

        when(groupService.updateGroup(
                groupId,
                UPDATED_NAME,
                null))
                .thenReturn(updatedGroup);

        // Act and Assert
        mockMvc.perform(put(GROUP_URL, groupId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(requestBody))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.id")
                        .value(groupId.toString()))

                .andExpect(jsonPath("$.name")
                        .value(UPDATED_NAME))

                .andExpect(jsonPath("$.description")
                        .doesNotExist());

        verify(groupService).updateGroup(
                groupId,
                UPDATED_NAME,
                null);
    }

    // ============================================================
    // Boundary values
    // ============================================================

    // 07. Accept exactly 150 group name characters
    @Test
    void shouldAcceptGroupNameWithExactly150Characters()
            throws Exception {

        // Arrange
        String name = "a".repeat(150);

        String requestBody = """
                {
                    "name": "%s",
                    "description": "University group"
                }
                """.formatted(name);

        updatedGroup.setName(name);
        updatedGroup.setDescription("University group");

        when(groupService.updateGroup(
                groupId,
                name,
                "University group"))
                .thenReturn(updatedGroup);

        // Act and Assert
        mockMvc.perform(put(GROUP_URL, groupId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(requestBody))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.id")
                        .value(groupId.toString()))

                .andExpect(jsonPath("$.name")
                        .value(name));

        verify(groupService).updateGroup(
                groupId,
                name,
                "University group");
    }

    // 08. Accept exactly 2000 description characters
    @Test
    void shouldAcceptDescriptionWithExactly2000Characters()
            throws Exception {

        // Arrange
        String description = "a".repeat(2000);

        String requestBody = """
                {
                    "name": "Java Study Group",
                    "description": "%s"
                }
                """.formatted(description);

        updatedGroup.setDescription(description);

        when(groupService.updateGroup(
                groupId,
                UPDATED_NAME,
                description))
                .thenReturn(updatedGroup);

        // Act and Assert
        mockMvc.perform(put(GROUP_URL, groupId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(requestBody))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.id")
                        .value(groupId.toString()))

                .andExpect(jsonPath("$.description")
                        .value(description));

        verify(groupService).updateGroup(
                groupId,
                UPDATED_NAME,
                description);
    }

    // ============================================================
    // Validation and exception handling
    // ============================================================

    // 09. Reject an empty group name
    @Test
    void shouldRejectUpdatingGroupWithEmptyName()
            throws Exception {

        // Arrange
        String requestBody = """
                {
                    "name": "",
                    "description": "University group"
                }
                """;

        // Act and Assert
        assertInvalidUpdate(
                requestBody,
                "",
                "University group",
                "Group name cannot be empty");
    }

    // 10. Reject a whitespace-only group name
    @Test
    void shouldRejectUpdatingGroupWithWhitespaceOnlyName()
            throws Exception {

        // Arrange
        String requestBody = """
                {
                    "name": "   ",
                    "description": "University group"
                }
                """;

        // Act and Assert
        assertInvalidUpdate(
                requestBody,
                "   ",
                "University group",
                "Group name cannot be empty");
    }

    // 11. Reject a missing group name
    @Test
    void shouldRejectUpdatingGroupWithoutName()
            throws Exception {

        // Arrange
        String requestBody = """
                {
                    "description": "University group"
                }
                """;

        // Act and Assert
        assertInvalidUpdate(
                requestBody,
                null,
                "University group",
                "Group name cannot be empty");
    }

    // 12. Reject an explicitly null group name
    @Test
    void shouldRejectUpdatingGroupWithNullName()
            throws Exception {

        // Arrange
        String requestBody = """
                {
                    "name": null,
                    "description": "University group"
                }
                """;

        // Act and Assert
        assertInvalidUpdate(
                requestBody,
                null,
                "University group",
                "Group name cannot be empty");
    }

    // 13. Reject a group name exceeding 150 characters
    @Test
    void shouldRejectUpdatingGroupWithTooLongName()
            throws Exception {

        // Arrange
        String longName = "a".repeat(151);

        String requestBody = """
                {
                    "name": "%s",
                    "description": "University group"
                }
                """.formatted(longName);

        // Act and Assert
        assertInvalidUpdate(
                requestBody,
                longName,
                "University group",
                "Group name must not exceed 150 characters");
    }

    // 14. Reject a description exceeding 2000 characters
    @Test
    void shouldRejectUpdatingGroupWithTooLongDescription()
            throws Exception {

        // Arrange
        String longDescription = "a".repeat(2001);

        String requestBody = """
                {
                    "name": "Java Study Group",
                    "description": "%s"
                }
                """.formatted(longDescription);

        // Act and Assert
        assertInvalidUpdate(
                requestBody,
                UPDATED_NAME,
                longDescription,
                "Group description must not exceed 2000 characters");
    }

    // ============================================================
    // Group identification
    // ============================================================

    // 15. Reject updates for a nonexistent group
    @Test
    void shouldReturnNotFoundWhenUpdatingNonexistentGroup()
            throws Exception {

        // Arrange
        when(groupService.updateGroup(
                groupId,
                UPDATED_NAME,
                UPDATED_DESCRIPTION))
                .thenThrow(new ResourceNotFoundException(
                        "Group",
                        groupId));

        // Act and Assert
        mockMvc.perform(put(GROUP_URL, groupId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(JSON_REQUEST))

                .andExpect(status().isNotFound())

                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))

                .andExpect(jsonPath("$.status")
                        .value(404))

                .andExpect(jsonPath("$.title")
                        .value("Not Found"))

                .andExpect(jsonPath("$.detail")
                        .value("Group not found: " + groupId));

        verify(groupService).updateGroup(
                groupId,
                UPDATED_NAME,
                UPDATED_DESCRIPTION);
    }

    // 16. Reject an invalid UUID
    @Test
    void shouldRejectUpdatingGroupWithInvalidUuid()
            throws Exception {

        // Act and Assert
        mockMvc.perform(put(GROUP_URL, "abc")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(JSON_REQUEST))

                .andExpect(status().isBadRequest());

        verifyNoInteractions(groupService);
    }

    // ============================================================
    // Invalid HTTP requests and content negotiation
    // ============================================================

    // 17. Reject malformed JSON and missing request bodies
    @Test
    void shouldRejectMalformedJsonAndMissingRequestBody()
            throws Exception {

        // Arrange
        String malformedJson = """
                {
                    "name": "Java Study Group",
                    "description":
                }
                """;

        // Act and Assert: Malformed JSON
        mockMvc.perform(put(GROUP_URL, groupId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(malformedJson))

                .andExpect(status().isBadRequest());

        // Act and Assert: Missing request body
        mockMvc.perform(put(GROUP_URL, groupId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON))

                .andExpect(status().isBadRequest());

        verifyNoInteractions(groupService);
    }

    // 18. Reject an unsupported input format
    @Test
    void shouldRejectUnsupportedUpdateInputFormat()
            throws Exception {

        // Act and Assert
        mockMvc.perform(put(GROUP_URL, groupId)
                .contentType(MediaType.TEXT_PLAIN)
                .accept(MediaType.APPLICATION_JSON)
                .content("Java Study Group"))

                .andExpect(status().isUnsupportedMediaType());

        verifyNoInteractions(groupService);
    }

    // 19. Reject an unsupported response format
    @Test
    void shouldRejectUnsupportedUpdateResponseFormat()
            throws Exception {

        // Act and Assert
        mockMvc.perform(put(GROUP_URL, groupId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.TEXT_PLAIN)
                .content(JSON_REQUEST))

                .andExpect(status().isNotAcceptable());

        verifyNoInteractions(groupService);
    }

    // ============================================================
    // Shared helper for invalid update requests
    // ============================================================

    private void assertInvalidUpdate(
            String requestBody,
            String name,
            String description,
            String expectedMessage) throws Exception {

        // Arrange
        when(groupService.updateGroup(
                groupId,
                name,
                description))
                .thenThrow(new IllegalArgumentException(
                        expectedMessage));

        // Act and Assert
        mockMvc.perform(put(GROUP_URL, groupId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(requestBody))

                .andExpect(status().isBadRequest())

                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))

                .andExpect(jsonPath("$.status")
                        .value(400))

                .andExpect(jsonPath("$.title")
                        .value("Bad Request"))

                .andExpect(jsonPath("$.detail")
                        .value(expectedMessage));

        verify(groupService).updateGroup(
                groupId,
                name,
                description);
    }
}