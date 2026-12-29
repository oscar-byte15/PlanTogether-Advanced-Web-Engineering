package de.fhdo.PlanTogether.controller.graphql;

import de.fhdo.PlanTogether.dto.event.EventDto;
import de.fhdo.PlanTogether.dto.group.GroupDto;
import de.fhdo.PlanTogether.repositories.EventRepository;
import de.fhdo.PlanTogether.repositories.GroupRepository;
import de.fhdo.PlanTogether.services.event.EventService;
import de.fhdo.PlanTogether.services.group.GroupService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.tester.AutoConfigureHttpGraphQlTester;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.graphql.ResponseError;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.graphql.test.tester.HttpGraphQlTester;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureHttpGraphQlTester
class GroupMutationGraphQlTest {

    // ============================================================
    // GraphQL documents
    // ============================================================

    private static final String CREATE_GROUP = """
            mutation CreateGroup($input: GroupInput!) {
                createGroup(input: $input) {
                    id
                    name
                    description
                    createdAt
                    events {
                        id
                        title
                    }
                }
            }
            """;

    private static final String UPDATE_GROUP = """
            mutation UpdateGroup(
                $groupId: ID!
                $input: GroupInput!
            ) {
                updateGroup(groupId: $groupId, input: $input) {
                    id
                    name
                    description
                    createdAt
                    events(page: 0, size: 2) {
                        id
                        title
                        groupId
                        status
                    }
                }
            }
            """;

    private static final String GET_EVENT_GROUP = """
            query EventGroup($eventId: ID!) {
                getEvent(eventId: $eventId) {
                    id
                    title
                    groupId
                    group {
                        id
                        name
                        description
                    }
                }
            }
            """;

    // ============================================================
    // Dependencies
    // ============================================================

    @Autowired
    private HttpGraphQlTester graphQlTester;

    @Autowired
    private GroupService groupService;

    @Autowired
    private EventService eventService;

    @Autowired
    private GroupRepository groupRepository;

    @Autowired
    private EventRepository eventRepository;

    // ============================================================
    // Test setup and cleanup
    // ============================================================

    private GroupDto testGroup;

    private final List<UUID> createdGroupIds = new ArrayList<>();

    @BeforeEach
    void setUp() {

        testGroup = groupService.createGroup(
                "Group Mutation Test " + UUID.randomUUID(),
                "Original group description");

        createdGroupIds.add(testGroup.getId());

        // Read persisted values to account for database timestamp precision.
        testGroup = groupService.getGroup(testGroup.getId());
    }

    @AfterEach
    void cleanUp() {

        for (UUID groupId : createdGroupIds) {

            eventRepository.deleteAll(
                    eventRepository.findByGroupId(groupId));

            groupRepository.deleteById(groupId);
        }

        createdGroupIds.clear();
    }

    // ============================================================
    // Group creation
    // ============================================================

    @Test
    void shouldCreateGroupWithAllAttributes() {

        GraphQlTester.Response response = createGroup(
                validGroupInput());

        response.errors().verify();

        UUID groupId = registerCreatedGroup(response);

        assertNotNull(groupId);

        response.path("createGroup.name")
                .entity(String.class)
                .isEqualTo("GraphQL Study Group");

        response.path("createGroup.description")
                .entity(String.class)
                .isEqualTo("Preparing for the university exam");

        String timestamp = response.path("createGroup.createdAt")
                .entity(String.class)
                .get();

        assertNotNull(timestamp);

        assertNotNull(LocalDateTime.parse(timestamp));
    }

    @Test
    void shouldPersistCreatedGroup() {

        GraphQlTester.Response response = createGroup(
                validGroupInput());

        response.errors().verify();

        UUID groupId = registerCreatedGroup(response);

        GroupDto persisted = groupService.getGroup(groupId);

        assertEquals(groupId, persisted.getId());

        assertEquals(
                "GraphQL Study Group",
                persisted.getName());

        assertEquals(
                "Preparing for the university exam",
                persisted.getDescription());

        assertNotNull(persisted.getCreatedAt());

        assertTrue(groupRepository.existsById(groupId));
    }

    @Test
    void shouldCreateGroupWithoutDescription() {

        GraphQlTester.Response response = createGroup(
                Map.of("name", "Minimal Group"));

        response.errors().verify();

        UUID groupId = registerCreatedGroup(response);

        response.path("createGroup.description")
                .valueIsNull();

        GroupDto persisted = groupService.getGroup(groupId);

        assertEquals("Minimal Group", persisted.getName());

        assertNull(persisted.getDescription());
    }

    @Test
    void shouldCreateGroupWithExplicitNullDescription() {

        Map<String, Object> input = new HashMap<>();

        input.put("name", "Null Description Group");
        input.put("description", null);

        GraphQlTester.Response response = createGroup(input);

        response.errors().verify();

        UUID groupId = registerCreatedGroup(response);

        response.path("createGroup.description")
                .valueIsNull();

        assertNull(
                groupService.getGroup(groupId).getDescription());
    }

    @Test
    void shouldTrimGroupNameDuringCreation() {

        GraphQlTester.Response response = createGroup(
                Map.of("name", "   Weekend Explorers   "));

        response.errors().verify();

        UUID groupId = registerCreatedGroup(response);

        response.path("createGroup.name")
                .entity(String.class)
                .isEqualTo("Weekend Explorers");

        assertEquals(
                "Weekend Explorers",
                groupService.getGroup(groupId).getName());
    }

    @Test
    void shouldReturnEmptyEventsForNewGroup() {

        GraphQlTester.Response response = createGroup(
                validGroupInput());

        response.errors().verify();

        UUID groupId = registerCreatedGroup(response);

        List<?> events = response
                .path("createGroup.events")
                .entityList(Map.class)
                .get();

        assertNotNull(events);
        assertTrue(events.isEmpty());

        assertTrue(
                eventRepository.findByGroupId(groupId).isEmpty());
    }

    @Test
    void shouldAcceptMaximumFieldLengthsDuringCreation() {

        Map<String, Object> input = Map.of(
                "name", "N".repeat(150),
                "description", "D".repeat(2000));

        GraphQlTester.Response response = createGroup(input);

        response.errors().verify();

        UUID groupId = registerCreatedGroup(response);

        GroupDto persisted = groupService.getGroup(groupId);

        assertEquals(150, persisted.getName().length());

        assertEquals(
                2000,
                persisted.getDescription().length());
    }

    @Test
    void shouldGenerateDifferentIdsForDifferentGroups() {

        GraphQlTester.Response first = createGroup(
                Map.of("name", "First Created Group"));

        first.errors().verify();

        UUID firstId = registerCreatedGroup(first);

        GraphQlTester.Response second = createGroup(
                Map.of("name", "Second Created Group"));

        second.errors().verify();

        UUID secondId = registerCreatedGroup(second);

        assertFalse(firstId.equals(secondId));

        assertTrue(groupRepository.existsById(firstId));

        assertTrue(groupRepository.existsById(secondId));
    }

    // ============================================================
    // Shared business validation
    // ============================================================

    private static Stream<Arguments> invalidGroupInputs() {

        return Stream.of(

                Arguments.of(
                        "Empty group name",
                        Map.of("name", ""),
                        "Group name cannot be empty"),

                Arguments.of(
                        "Whitespace-only group name",
                        Map.of("name", "   "),
                        "Group name cannot be empty"),

                Arguments.of(
                        "Group name exceeds 150 characters",
                        Map.of("name", "N".repeat(151)),
                        "Group name must not exceed 150 characters"),

                Arguments.of(
                        "Description exceeds 2000 characters",
                        Map.of(
                                "name", "Invalid description",
                                "description", "D".repeat(2001)),
                        "Group description must not exceed 2000 characters")
        );
    }

    @ParameterizedTest(name = "Creation rejects {0}")
    @MethodSource("invalidGroupInputs")
    void shouldRejectInvalidGroupCreation(
            String scenario,
            Map<String, Object> input,
            String expectedMessage) {

        long countBefore = groupRepository.count();

        GraphQlTester.Response response = createGroup(input);

        assertBusinessError(
                response,
                "BAD_REQUEST",
                "createGroup",
                expectedMessage);

        assertEquals(
                countBefore,
                groupRepository.count(),
                scenario);
    }

    @ParameterizedTest(name = "Update rejects {0}")
    @MethodSource("invalidGroupInputs")
    void shouldRejectInvalidGroupUpdate(
            String scenario,
            Map<String, Object> input,
            String expectedMessage) {

        long countBefore = groupRepository.count();

        GraphQlTester.Response response = updateGroup(
                testGroup.getId().toString(),
                input);

        assertBusinessError(
                response,
                "BAD_REQUEST",
                "updateGroup",
                expectedMessage);

        GroupDto unchanged = groupService.getGroup(
                testGroup.getId());

        assertGroupInformationEquals(testGroup, unchanged);

        assertEquals(
                countBefore,
                groupRepository.count(),
                scenario);
    }

    // ============================================================
    // GraphQL input validation
    // ============================================================

    private static Stream<Arguments> invalidSchemaInputs() {

        Map<String, Object> nullName = new HashMap<>();

        nullName.put("name", null);

        return Stream.of(

                Arguments.of(
                        "Missing group name",
                        Map.of("description", "Missing name")),

                Arguments.of(
                        "Null group name",
                        nullName),

                Arguments.of(
                        "Client-assigned identifier",
                        Map.of(
                                "name", "Forbidden identifier",
                                "id", UUID.randomUUID().toString())),

                Arguments.of(
                        "Client-assigned timestamp",
                        Map.of(
                                "name", "Forbidden timestamp",
                                "createdAt", "2020-01-01T10:00:00")),

                Arguments.of(
                        "Direct event collection assignment",
                        Map.of(
                                "name", "Forbidden events",
                                "events", List.of()))
        );
    }

    @ParameterizedTest(name = "Creation schema rejects {0}")
    @MethodSource("invalidSchemaInputs")
    void shouldRejectInvalidCreationInputFields(
            String scenario,
            Map<String, Object> input) {

        long countBefore = groupRepository.count();

        GraphQlTester.Response response = createGroup(input);

        assertInputRejected(response);

        assertEquals(
                countBefore,
                groupRepository.count(),
                scenario);
    }

    @ParameterizedTest(name = "Update schema rejects {0}")
    @MethodSource("invalidSchemaInputs")
    void shouldRejectInvalidUpdateInputFields(
            String scenario,
            Map<String, Object> input) {

        long countBefore = groupRepository.count();

        GraphQlTester.Response response = updateGroup(
                testGroup.getId().toString(),
                input);

        assertInputRejected(response);

        GroupDto persisted = groupService.getGroup(
                testGroup.getId());

        assertGroupInformationEquals(testGroup, persisted);

        assertEquals(
                countBefore,
                groupRepository.count(),
                scenario);
    }

    @Test
    void shouldRejectMissingCreationInput() {

        String document = """
                mutation {
                    createGroup {
                        id
                    }
                }
                """;

        long countBefore = groupRepository.count();

        GraphQlTester.Response response = graphQlTester
                .document(document)
                .execute();

        assertInputRejected(response);

        assertEquals(countBefore, groupRepository.count());
    }

    @Test
    void shouldRejectMissingUpdateGroupId() {

        String document = """
                mutation {
                    updateGroup(input: {name: "Updated Group"}) {
                        id
                    }
                }
                """;

        GraphQlTester.Response response = graphQlTester
                .document(document)
                .execute();

        assertInputRejected(response);

        assertGroupInformationEquals(
                testGroup,
                groupService.getGroup(testGroup.getId()));
    }

    // ============================================================
    // Group updates
    // ============================================================

    @Test
    void shouldFullyUpdateExistingGroup() {

        GraphQlTester.Response response = updateGroup(
                testGroup.getId().toString(),
                validGroupInput());

        response.errors().verify();

        response.path("updateGroup.id")
                .entity(String.class)
                .isEqualTo(testGroup.getId().toString());

        response.path("updateGroup.name")
                .entity(String.class)
                .isEqualTo("GraphQL Study Group");

        response.path("updateGroup.description")
                .entity(String.class)
                .isEqualTo("Preparing for the university exam");

        GroupDto persisted = groupService.getGroup(
                testGroup.getId());

        assertEquals(
                "GraphQL Study Group",
                persisted.getName());

        assertEquals(
                "Preparing for the university exam",
                persisted.getDescription());
    }

    @Test
    void shouldPreserveGroupIdDuringUpdate() {

        UUID originalId = testGroup.getId();

        long countBefore = groupRepository.count();

        GraphQlTester.Response response = updateGroup(
                originalId.toString(),
                validGroupInput());

        response.errors().verify();

        response.path("updateGroup.id")
                .entity(String.class)
                .isEqualTo(originalId.toString());

        assertEquals(
                originalId,
                groupService.getGroup(originalId).getId());

        assertEquals(countBefore, groupRepository.count());
    }

    @Test
    void shouldPreserveCreationTimestampDuringUpdate() {

        LocalDateTime originalTimestamp = testGroup.getCreatedAt();

        GraphQlTester.Response response = updateGroup(
                testGroup.getId().toString(),
                validGroupInput());

        response.errors().verify();

        String timestamp = response.path("updateGroup.createdAt")
                .entity(String.class)
                .get();

        assertEquals(
                originalTimestamp,
                LocalDateTime.parse(timestamp));

        GroupDto persisted = groupService.getGroup(
                testGroup.getId());

        assertEquals(originalTimestamp, persisted.getCreatedAt());
    }

    @Test
    void shouldClearOmittedDescriptionDuringFullUpdate() {

        assertNotNull(testGroup.getDescription());

        GraphQlTester.Response response = updateGroup(
                testGroup.getId().toString(),
                Map.of("name", "Updated Minimal Group"));

        response.errors().verify();

        response.path("updateGroup.description")
                .valueIsNull();

        GroupDto persisted = groupService.getGroup(
                testGroup.getId());

        assertEquals("Updated Minimal Group", persisted.getName());

        assertNull(persisted.getDescription());
    }

    @Test
    void shouldClearExplicitNullDescriptionDuringUpdate() {

        Map<String, Object> input = new HashMap<>();

        input.put("name", "Updated Group");
        input.put("description", null);

        GraphQlTester.Response response = updateGroup(
                testGroup.getId().toString(),
                input);

        response.errors().verify();

        response.path("updateGroup.description")
                .valueIsNull();

        assertNull(
                groupService.getGroup(
                        testGroup.getId()).getDescription());
    }

    @Test
    void shouldTrimGroupNameDuringUpdate() {

        GraphQlTester.Response response = updateGroup(
                testGroup.getId().toString(),
                Map.of("name", "   Updated Group   "));

        response.errors().verify();

        response.path("updateGroup.name")
                .entity(String.class)
                .isEqualTo("Updated Group");

        assertEquals(
                "Updated Group",
                groupService.getGroup(testGroup.getId()).getName());
    }

    @Test
    void shouldAcceptMaximumFieldLengthsDuringUpdate() {

        Map<String, Object> input = Map.of(
                "name", "N".repeat(150),
                "description", "D".repeat(2000));

        GraphQlTester.Response response = updateGroup(
                testGroup.getId().toString(),
                input);

        response.errors().verify();

        GroupDto persisted = groupService.getGroup(
                testGroup.getId());

        assertEquals(150, persisted.getName().length());

        assertEquals(
                2000,
                persisted.getDescription().length());
    }

    @Test
    void shouldPreserveDataWhenRepeatingIdenticalUpdate() {

        long countBefore = groupRepository.count();

        GraphQlTester.Response firstResponse = updateGroup(
                testGroup.getId().toString(),
                validGroupInput());

        firstResponse.errors().verify();

        GroupDto firstUpdate = groupService.getGroup(
                testGroup.getId());

        GraphQlTester.Response secondResponse = updateGroup(
                testGroup.getId().toString(),
                validGroupInput());

        secondResponse.errors().verify();

        GroupDto secondUpdate = groupService.getGroup(
                testGroup.getId());

        assertGroupInformationEquals(firstUpdate, secondUpdate);

        assertEquals(countBefore, groupRepository.count());
    }

    // ============================================================
    // Relationship preservation
    // ============================================================

    @Test
    void shouldPreserveAssociatedEventDuringGroupUpdate() {

        EventDto event = createAssociatedEvent("Associated Event");

        GraphQlTester.Response response = updateGroup(
                testGroup.getId().toString(),
                validGroupInput());

        response.errors().verify();

        response.path("updateGroup.events[0].id")
                .entity(String.class)
                .isEqualTo(event.getId().toString());

        response.path("updateGroup.events[0].groupId")
                .entity(String.class)
                .isEqualTo(testGroup.getId().toString());

        EventDto persisted = eventService.getEvent(event.getId());

        assertEquals(event.getGroupId(), persisted.getGroupId());

        assertEquals(event.getTitle(), persisted.getTitle());

        assertEquals(event.getStatus(), persisted.getStatus());

        assertEquals(
                1,
                eventRepository.findByGroupId(
                        testGroup.getId()).size());
    }

    @Test
    void shouldExposeUpdatedGroupThroughEventRelationship() {

        EventDto event = createAssociatedEvent("Relationship Event");

        updateGroup(
                testGroup.getId().toString(),
                validGroupInput())
                .errors()
                .verify();

        GraphQlTester.Response response = graphQlTester
                .document(GET_EVENT_GROUP)
                .variable("eventId", event.getId().toString())
                .execute();

        response.errors().verify();

        response.path("getEvent.group.id")
                .entity(String.class)
                .isEqualTo(testGroup.getId().toString());

        response.path("getEvent.group.name")
                .entity(String.class)
                .isEqualTo("GraphQL Study Group");

        response.path("getEvent.group.description")
                .entity(String.class)
                .isEqualTo("Preparing for the university exam");
    }

    @Test
    void shouldPreservePaginationDuringGroupUpdate() {

        createAssociatedEvent("Charlie Event");
        createAssociatedEvent("Alpha Event");
        createAssociatedEvent("Bravo Event");

        GraphQlTester.Response response = updateGroup(
                testGroup.getId().toString(),
                validGroupInput());

        response.errors().verify();

        List<String> titles = response
                .path("updateGroup.events[*].title")
                .entityList(String.class)
                .get();

        assertEquals(
                List.of("Alpha Event", "Bravo Event"),
                titles);

        assertEquals(
                3,
                eventRepository.findByGroupId(
                        testGroup.getId()).size());
    }

    @Test
    void shouldPreserveCancelledEventsDuringGroupUpdate() {

        EventDto event = createAssociatedEvent("Cancelled Event");

        eventService.cancelEvent(event.getId());

        GraphQlTester.Response response = updateGroup(
                testGroup.getId().toString(),
                validGroupInput());

        response.errors().verify();

        response.path("updateGroup.events[0].id")
                .entity(String.class)
                .isEqualTo(event.getId().toString());

        response.path("updateGroup.events[0].status")
                .entity(String.class)
                .isEqualTo("CANCELLED");

        response.path("updateGroup.events[0].groupId")
                .entity(String.class)
                .isEqualTo(testGroup.getId().toString());
    }

    @Test
    void shouldPreserveAssociatedEventsAfterRejectedUpdate() {

        EventDto event = createAssociatedEvent("Protected Event");

        GraphQlTester.Response response = updateGroup(
                testGroup.getId().toString(),
                Map.of("name", ""));

        assertBusinessError(
                response,
                "BAD_REQUEST",
                "updateGroup",
                "Group name cannot be empty");

        EventDto persisted = eventService.getEvent(event.getId());

        assertEquals(testGroup.getId(), persisted.getGroupId());

        assertEquals(event.getTitle(), persisted.getTitle());

        assertGroupInformationEquals(
                testGroup,
                groupService.getGroup(testGroup.getId()));
    }

    // ============================================================
    // Error handling
    // ============================================================

    @Test
    void shouldRejectUpdateForNonexistentGroup() {

        UUID missingId = UUID.randomUUID();

        long countBefore = groupRepository.count();

        GraphQlTester.Response response = updateGroup(
                missingId.toString(),
                validGroupInput());

        assertBusinessError(
                response,
                "NOT_FOUND",
                "updateGroup",
                "Group not found: " + missingId);

        assertEquals(countBefore, groupRepository.count());
    }

    @Test
    void shouldRejectUpdateWithInvalidGroupUuid() {

        GraphQlTester.Response response = updateGroup(
                "abc",
                validGroupInput());

        assertBusinessError(
                response,
                "BAD_REQUEST",
                "updateGroup",
                "Invalid argument value or format");

        assertGroupInformationEquals(
                testGroup,
                groupService.getGroup(testGroup.getId()));
    }

    @Test
    void shouldPreserveSuccessfulMutationAfterFailedMutation() {

        String document = """
                mutation PartialGroupUpdate(
                    $missingId: ID!
                    $validId: ID!
                    $input: GroupInput!
                ) {
                    failed: updateGroup(
                        groupId: $missingId,
                        input: $input
                    ) {
                        id
                    }

                    successful: updateGroup(
                        groupId: $validId,
                        input: $input
                    ) {
                        id
                        name
                    }
                }
                """;

        GraphQlTester.Response response = graphQlTester
                .document(document)
                .variable("missingId", UUID.randomUUID().toString())
                .variable("validId", testGroup.getId().toString())
                .variable("input", validGroupInput())
                .execute();

        response.errors().satisfy(errors -> {

            assertEquals(1, errors.size());

            ResponseError error = errors.get(0);

            assertEquals(
                    "NOT_FOUND",
                    String.valueOf(error.getErrorType()));

            assertEquals("failed", error.getPath());
        });

        response.path("failed").valueIsNull();

        response.path("successful.id")
                .entity(String.class)
                .isEqualTo(testGroup.getId().toString());

        response.path("successful.name")
                .entity(String.class)
                .isEqualTo("GraphQL Study Group");

        GroupDto persisted = groupService.getGroup(
                testGroup.getId());

        assertEquals("GraphQL Study Group", persisted.getName());
    }

    // ============================================================
    // Helper methods
    // ============================================================

    private Map<String, Object> validGroupInput() {

        return Map.of(
                "name", "GraphQL Study Group",
                "description", "Preparing for the university exam");
    }

    private GraphQlTester.Response createGroup(
            Map<String, Object> input) {

        return graphQlTester
                .document(CREATE_GROUP)
                .variable("input", input)
                .execute();
    }

    private GraphQlTester.Response updateGroup(
            String groupId,
            Map<String, Object> input) {

        return graphQlTester
                .document(UPDATE_GROUP)
                .variable("groupId", groupId)
                .variable("input", input)
                .execute();
    }

    private UUID registerCreatedGroup(
            GraphQlTester.Response response) {

        String id = response
                .path("createGroup.id")
                .entity(String.class)
                .get();

        UUID groupId = UUID.fromString(id);

        createdGroupIds.add(groupId);

        return groupId;
    }

    private EventDto createAssociatedEvent(String title) {

        LocalDateTime start = LocalDateTime.now()
                .plusDays(10)
                .withHour(10)
                .withMinute(0)
                .withSecond(0)
                .withNano(0);

        return eventService.createEvent(
                testGroup.getId(),
                title,
                "Group mutation relationship test",
                "University",
                start,
                start.plusHours(2));
    }

    private void assertGroupInformationEquals(
            GroupDto expected,
            GroupDto actual) {

        assertEquals(expected.getId(), actual.getId());

        assertEquals(expected.getName(), actual.getName());

        assertEquals(
                expected.getDescription(),
                actual.getDescription());

        assertEquals(
                expected.getCreatedAt(),
                actual.getCreatedAt());
    }

    private void assertBusinessError(
            GraphQlTester.Response response,
            String classification,
            String path,
            String message) {

        response.errors().satisfy(errors -> {

            assertEquals(1, errors.size());

            ResponseError error = errors.get(0);

            assertEquals(
                    classification,
                    String.valueOf(error.getErrorType()));

            assertEquals(path, error.getPath());

            assertEquals(message, error.getMessage());

            assertFalse(
                    error.getMessage().contains("INTERNAL_ERROR"));
        });

        response.path(path).valueIsNull();
    }

    private void assertInputRejected(
            GraphQlTester.Response response) {

        response.errors().satisfy(errors -> {

            assertFalse(errors.isEmpty());

            for (ResponseError error : errors) {

                assertNotNull(error.getMessage());

                assertFalse(error.getMessage().isBlank());

                assertFalse(
                        "INTERNAL_ERROR".equals(
                                String.valueOf(error.getErrorType())));
            }
        });
    }
}
