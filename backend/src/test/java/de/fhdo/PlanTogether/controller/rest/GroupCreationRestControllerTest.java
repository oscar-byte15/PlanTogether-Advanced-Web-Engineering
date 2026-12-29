package de.fhdo.PlanTogether.controller.rest;

import de.fhdo.PlanTogether.controllers.rest.GroupRestController;
import de.fhdo.PlanTogether.dto.group.GroupDto;
import de.fhdo.PlanTogether.services.group.GroupService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.xpath;

@WebMvcTest(GroupRestController.class)
class GroupCreationRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GroupService groupService;

    private UUID groupId;

    private GroupDto createdGroup;

    private static final String GROUPS_URL = "/api/groups";

    private static final String GROUP_NAME = "Java Study Group";

    private static final String GROUP_DESCRIPTION = "Preparing for the university exam";

    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 12, 24, 10, 30);

    private static final String JSON_REQUEST = """
            {
                "name": "Java Study Group",
                "description": "Preparing for the university exam"
            }
            """;

    private static final String XML_REQUEST = """
            <CreateGroupRequest>
                <name>Java Study Group</name>
                <description>Preparing for the university exam</description>
            </CreateGroupRequest>
            """;

    // Prepare independent test data before every test
    @BeforeEach
    void setUp() {

        groupId = UUID.randomUUID();

        createdGroup = new GroupDto();

        createdGroup.setId(groupId);
        createdGroup.setName(GROUP_NAME);
        createdGroup.setDescription(GROUP_DESCRIPTION);
        createdGroup.setCreatedAt(CREATED_AT);
    }

    // ============================================================
    // Successful group creation
    // ============================================================

    // 01. Create a group using JSON
    @Test
    void shouldCreateGroupUsingJson() throws Exception {

        // Arrange
        when(groupService.createGroup(
                GROUP_NAME,
                GROUP_DESCRIPTION))
                .thenReturn(createdGroup);

        // Act and Assert
        mockMvc.perform(post(GROUPS_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(JSON_REQUEST))

                .andExpect(status().isCreated())

                .andExpect(header().string(
                        HttpHeaders.LOCATION,
                        GROUPS_URL + "/" + groupId))

                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))

                .andExpect(jsonPath("$.id")
                        .value(groupId.toString()))

                .andExpect(jsonPath("$.name")
                        .value(GROUP_NAME))

                .andExpect(jsonPath("$.description")
                        .value(GROUP_DESCRIPTION))

                .andExpect(jsonPath("$.createdAt")
                        .value("2026-12-24T10:30:00"));

        verify(groupService).createGroup(
                GROUP_NAME,
                GROUP_DESCRIPTION);
    }

    // 02. Create a group using XML
    @Test
    void shouldCreateGroupUsingXml() throws Exception {

        // Arrange
        when(groupService.createGroup(
                GROUP_NAME,
                GROUP_DESCRIPTION))
                .thenReturn(createdGroup);

        // Act and Assert
        mockMvc.perform(post(GROUPS_URL)
                .contentType(MediaType.APPLICATION_XML)
                .accept(MediaType.APPLICATION_XML)
                .content(XML_REQUEST))

                .andExpect(status().isCreated())

                .andExpect(header().string(
                        HttpHeaders.LOCATION,
                        GROUPS_URL + "/" + groupId))

                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_XML))

                .andExpect(xpath("/GroupDto/id")
                        .string(groupId.toString()))

                .andExpect(xpath("/GroupDto/name")
                        .string(GROUP_NAME))

                .andExpect(xpath("/GroupDto/description")
                        .string(GROUP_DESCRIPTION))

                .andExpect(xpath("/GroupDto/createdAt")
                        .string("2026-12-24T10:30:00"));

        verify(groupService).createGroup(
                GROUP_NAME,
                GROUP_DESCRIPTION);
    }

    // 03. Accept JSON input and return XML
    @Test
    void shouldAcceptJsonAndReturnXml() throws Exception {

        // Arrange
        when(groupService.createGroup(
                GROUP_NAME,
                GROUP_DESCRIPTION))
                .thenReturn(createdGroup);

        // Act and Assert
        mockMvc.perform(post(GROUPS_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_XML)
                .content(JSON_REQUEST))

                .andExpect(status().isCreated())

                .andExpect(header().string(
                        HttpHeaders.LOCATION,
                        GROUPS_URL + "/" + groupId))

                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_XML))

                .andExpect(xpath("/GroupDto/id")
                        .string(groupId.toString()))

                .andExpect(xpath("/GroupDto/name")
                        .string(GROUP_NAME))

                .andExpect(xpath("/GroupDto/description")
                        .string(GROUP_DESCRIPTION));

        verify(groupService).createGroup(
                GROUP_NAME,
                GROUP_DESCRIPTION);
    }

    // 04. Accept XML input and return JSON
    @Test
    void shouldAcceptXmlAndReturnJson() throws Exception {

        // Arrange
        when(groupService.createGroup(
                GROUP_NAME,
                GROUP_DESCRIPTION))
                .thenReturn(createdGroup);

        // Act and Assert
        mockMvc.perform(post(GROUPS_URL)
                .contentType(MediaType.APPLICATION_XML)
                .accept(MediaType.APPLICATION_JSON)
                .content(XML_REQUEST))

                .andExpect(status().isCreated())

                .andExpect(header().string(
                        HttpHeaders.LOCATION,
                        GROUPS_URL + "/" + groupId))

                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))

                .andExpect(jsonPath("$.id")
                        .value(groupId.toString()))

                .andExpect(jsonPath("$.name")
                        .value(GROUP_NAME))

                .andExpect(jsonPath("$.description")
                        .value(GROUP_DESCRIPTION));

        verify(groupService).createGroup(
                GROUP_NAME,
                GROUP_DESCRIPTION);
    }

    // ============================================================
    // Optional group description
    // ============================================================

    // 05. Create a group without providing a description
    @Test
    void shouldCreateGroupWithoutDescription() throws Exception {

        // Arrange
        String requestBody = """
                {
                    "name": "Java Study Group"
                }
                """;

        createdGroup.setDescription(null);

        when(groupService.createGroup(GROUP_NAME, null))
                .thenReturn(createdGroup);

        // Act and Assert
        mockMvc.perform(post(GROUPS_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(requestBody))

                .andExpect(status().isCreated())

                .andExpect(header().string(
                        HttpHeaders.LOCATION,
                        GROUPS_URL + "/" + groupId))

                .andExpect(jsonPath("$.id")
                        .value(groupId.toString()))

                .andExpect(jsonPath("$.name")
                        .value(GROUP_NAME))

                .andExpect(jsonPath("$.description")
                        .doesNotExist());

        verify(groupService).createGroup(GROUP_NAME, null);
    }

    // 06. Create a group with an explicitly null description
    @Test
    void shouldCreateGroupWithNullDescription() throws Exception {

        // Arrange
        String requestBody = """
                {
                    "name": "Java Study Group",
                    "description": null
                }
                """;

        createdGroup.setDescription(null);

        when(groupService.createGroup(GROUP_NAME, null))
                .thenReturn(createdGroup);

        // Act and Assert
        mockMvc.perform(post(GROUPS_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(requestBody))

                .andExpect(status().isCreated())

                .andExpect(jsonPath("$.id")
                        .value(groupId.toString()))

                .andExpect(jsonPath("$.name")
                        .value(GROUP_NAME))

                .andExpect(jsonPath("$.description")
                        .doesNotExist());

        verify(groupService).createGroup(GROUP_NAME, null);
    }

    // ============================================================
    // Group validation and exception handling
    // ============================================================

    // 07. Reject an empty group name
    @Test
    void shouldRejectEmptyGroupName() throws Exception {

        // Arrange
        String requestBody = """
                {
                    "name": "",
                    "description": "University group"
                }
                """;

        when(groupService.createGroup(
                "",
                "University group"))
                .thenThrow(new IllegalArgumentException(
                        "Group name cannot be empty"));

        // Act and Assert
        mockMvc.perform(post(GROUPS_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(requestBody))

                .andExpect(status().isBadRequest())

                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))

                .andExpect(jsonPath("$.status").value(400))

                .andExpect(jsonPath("$.detail")
                        .value("Group name cannot be empty"));

        verify(groupService).createGroup(
                "",
                "University group");
    }

    // 08. Reject a whitespace-only group name
    @Test
    void shouldRejectWhitespaceOnlyGroupName() throws Exception {

        // Arrange
        String requestBody = """
                {
                    "name": "   ",
                    "description": "University group"
                }
                """;

        when(groupService.createGroup(
                "   ",
                "University group"))
                .thenThrow(new IllegalArgumentException(
                        "Group name cannot be empty"));

        // Act and Assert
        mockMvc.perform(post(GROUPS_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(requestBody))

                .andExpect(status().isBadRequest())

                .andExpect(jsonPath("$.status").value(400))

                .andExpect(jsonPath("$.detail")
                        .value("Group name cannot be empty"));

        verify(groupService).createGroup(
                "   ",
                "University group");
    }

    // 09. Reject a request without a group name
    @Test
    void shouldRejectMissingGroupName() throws Exception {

        // Arrange
        String requestBody = """
                {
                    "description": "University group"
                }
                """;

        when(groupService.createGroup(
                null,
                "University group"))
                .thenThrow(new IllegalArgumentException(
                        "Group name cannot be empty"));

        // Act and Assert
        mockMvc.perform(post(GROUPS_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(requestBody))

                .andExpect(status().isBadRequest())

                .andExpect(jsonPath("$.status").value(400))

                .andExpect(jsonPath("$.detail")
                        .value("Group name cannot be empty"));

        verify(groupService).createGroup(
                null,
                "University group");
    }

    // 10. Reject an explicitly null group name
    @Test
    void shouldRejectNullGroupName() throws Exception {

        // Arrange
        String requestBody = """
                {
                    "name": null,
                    "description": "University group"
                }
                """;

        when(groupService.createGroup(
                null,
                "University group"))
                .thenThrow(new IllegalArgumentException(
                        "Group name cannot be empty"));

        // Act and Assert
        mockMvc.perform(post(GROUPS_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(requestBody))

                .andExpect(status().isBadRequest())

                .andExpect(jsonPath("$.status").value(400))

                .andExpect(jsonPath("$.detail")
                        .value("Group name cannot be empty"));

        verify(groupService).createGroup(
                null,
                "University group");
    }

    // 11. Reject a group name exceeding 150 characters
    @Test
    void shouldRejectGroupNameExceeding150Characters()
            throws Exception {

        // Arrange
        String longName = "a".repeat(151);

        String requestBody = """
                {
                    "name": "%s",
                    "description": "University group"
                }
                """.formatted(longName);

        when(groupService.createGroup(
                longName,
                "University group"))
                .thenThrow(new IllegalArgumentException(
                        "Group name must not exceed 150 characters"));

        // Act and Assert
        mockMvc.perform(post(GROUPS_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(requestBody))

                .andExpect(status().isBadRequest())

                .andExpect(jsonPath("$.status").value(400))

                .andExpect(jsonPath("$.detail")
                        .value("Group name must not exceed 150 characters"));

        verify(groupService).createGroup(
                longName,
                "University group");
    }

    // 12. Reject a description exceeding 2000 characters
    @Test
    void shouldRejectGroupDescriptionExceeding2000Characters()
            throws Exception {

        // Arrange
        String longDescription = "a".repeat(2001);

        String requestBody = """
                {
                    "name": "Java Study Group",
                    "description": "%s"
                }
                """.formatted(longDescription);

        when(groupService.createGroup(
                GROUP_NAME,
                longDescription))
                .thenThrow(new IllegalArgumentException(
                        "Group description must not exceed 2000 characters"));

        // Act and Assert
        mockMvc.perform(post(GROUPS_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(requestBody))

                .andExpect(status().isBadRequest())

                .andExpect(jsonPath("$.status").value(400))

                .andExpect(jsonPath("$.detail")
                        .value("Group description must not exceed 2000 characters"));

        verify(groupService).createGroup(
                GROUP_NAME,
                longDescription);
    }

    // ============================================================
    // Invalid HTTP requests and content negotiation
    // ============================================================

    // 13. Reject malformed JSON
    @Test
    void shouldRejectMalformedJson() throws Exception {

        // Arrange
        String malformedJson = """
                {
                    "name": "Java Study Group",
                    "description":
                }
                """;

        // Act and Assert
        mockMvc.perform(post(GROUPS_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(malformedJson))

                .andExpect(status().isBadRequest());

        verifyNoInteractions(groupService);
    }

    // 14. Reject a missing request body
    @Test
    void shouldRejectMissingRequestBody() throws Exception {

        // Act and Assert
        mockMvc.perform(post(GROUPS_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON))

                .andExpect(status().isBadRequest());

        verifyNoInteractions(groupService);
    }

    // 15. Reject an unsupported input format
    @Test
    void shouldRejectUnsupportedInputFormat() throws Exception {

        // Act and Assert
        mockMvc.perform(post(GROUPS_URL)
                .contentType(MediaType.TEXT_PLAIN)
                .accept(MediaType.APPLICATION_JSON)
                .content("Java Study Group"))

                .andExpect(status().isUnsupportedMediaType());

        verifyNoInteractions(groupService);
    }

    // 16. Reject an unsupported response format
    @Test
    void shouldRejectUnsupportedResponseFormat() throws Exception {

        // Act and Assert
        mockMvc.perform(post(GROUPS_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.TEXT_PLAIN)
                .content(JSON_REQUEST))

                .andExpect(status().isNotAcceptable());

        verifyNoInteractions(groupService);
    }
}