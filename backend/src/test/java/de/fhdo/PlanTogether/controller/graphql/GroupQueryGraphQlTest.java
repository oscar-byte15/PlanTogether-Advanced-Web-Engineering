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

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.tester.AutoConfigureHttpGraphQlTester;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.graphql.ResponseError;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.graphql.test.tester.HttpGraphQlTester;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureHttpGraphQlTester
class GroupQueryGraphQlTest {

    // ============================================================
    // GraphQL documents
    // ============================================================

    private static final String GET_GROUP = """
            query GetGroup($groupId: ID!) {
                getGroup(groupId: $groupId) {
                    id
                    name
                    description
                    createdAt
                }
            }
            """;

    private static final String GET_ALL_GROUPS = """
            query {
                getGroups {
                    id
                    name
                    description
                    createdAt
                }
            }
            """;

    private static final String GET_GROUP_EVENTS = """
            query GroupEvents($groupId: ID!) {
                getGroup(groupId: $groupId) {
                    id
                    name
                    events {
                        id
                        groupId
                        title
                        status
                    }
                }
            }
            """;

    private static final String GET_PAGINATED_EVENTS = """
            query PaginatedEvents(
                $groupId: ID!
                $page: Int!
                $size: Int!
            ) {
                getGroup(groupId: $groupId) {
                    id
                    events(page: $page, size: $size) {
                        id
                        groupId
                        title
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
    // Test data
    // ============================================================

    private GroupDto primaryGroup;
    private GroupDto secondaryGroup;
    private GroupDto emptyGroup;

    private final List<UUID> createdGroupIds = new ArrayList<>();
    private final List<UUID> createdEventIds = new ArrayList<>();

    // ============================================================
    // Setup and cleanup
    // ============================================================

    @BeforeEach
    void setUp() {

        String unique = UUID.randomUUID().toString();

        primaryGroup = createTestGroup(
                "Primary Group " + unique,
                "Primary GraphQL test group");

        secondaryGroup = createTestGroup(
                "Secondary Group " + unique,
                "Secondary GraphQL test group");

        emptyGroup = createTestGroup(
                "Empty Group " + unique,
                null);
    }

    @AfterEach
    void cleanUp() {

        // Remove dependent events before deleting their groups.
        eventRepository.deleteAllById(createdEventIds);

        groupRepository.deleteAllById(createdGroupIds);

        createdEventIds.clear();
        createdGroupIds.clear();
    }

    private GroupDto createTestGroup(
            String name,
            String description) {

        GroupDto group = groupService.createGroup(
                name,
                description);

        createdGroupIds.add(group.getId());

        return group;
    }

    private EventDto createTestEvent(
            GroupDto group,
            String title) {

        LocalDateTime start = LocalDateTime.now()
                .plusDays(10)
                .withHour(10)
                .withMinute(0)
                .withSecond(0)
                .withNano(0);

        EventDto event = eventService.createEvent(
                group.getId(),
                title,
                "GraphQL relationship test",
                "University",
                start,
                start.plusHours(2));

        createdEventIds.add(event.getId());

        return event;
    }

    private List<EventDto> createNumberedEvents(
            GroupDto group,
            int count) {

        List<EventDto> events = new ArrayList<>();

        for (int i = 1; i <= count; i++) {

            String title = String.format("Event %03d", i);

            events.add(createTestEvent(group, title));
        }

        return events;
    }

    // ============================================================
    // 1. Retrieve all groups
    // ============================================================

    @Test
    void shouldRetrieveAllGroups() {

        GraphQlTester.Response response = graphQlTester
                .document(GET_ALL_GROUPS)
                .execute();

        response.errors().verify();

        List<String> groupIds = response
                .path("getGroups[*].id")
                .entityList(String.class)
                .get();

        assertTrue(groupIds.contains(
                primaryGroup.getId().toString()));

        assertTrue(groupIds.contains(
                secondaryGroup.getId().toString()));

        assertTrue(groupIds.contains(
                emptyGroup.getId().toString()));

        assertEquals(
                groupIds.size(),
                new HashSet<>(groupIds).size(),
                "Group IDs must be unique");
    }

    // ============================================================
    // 2. Retrieve an individual group
    // ============================================================

    @Test
    void shouldRetrieveIndividualGroup() {

        GraphQlTester.Response response = graphQlTester
                .document(GET_GROUP)
                .variable(
                        "groupId",
                        primaryGroup.getId().toString())
                .execute();

        response.errors().verify();

        response.path("getGroup.id")
                .entity(String.class)
                .isEqualTo(primaryGroup.getId().toString());

        response.path("getGroup.name")
                .entity(String.class)
                .isEqualTo(primaryGroup.getName());

        response.path("getGroup.description")
                .entity(String.class)
                .isEqualTo("Primary GraphQL test group");

        String createdAt = response.path("getGroup.createdAt")
                .entity(String.class)
                .get();

        assertNotNull(createdAt);

        assertNotNull(LocalDateTime.parse(createdAt));
    }

    // ============================================================
    // 3. Retrieve a group without a description
    // ============================================================

    @Test
    void shouldRetrieveGroupWithoutDescription() {

        GraphQlTester.Response response = graphQlTester
                .document(GET_GROUP)
                .variable(
                        "groupId",
                        emptyGroup.getId().toString())
                .execute();

        response.errors().verify();

        response.path("getGroup.id")
                .entity(String.class)
                .isEqualTo(emptyGroup.getId().toString());

        response.path("getGroup.name")
                .entity(String.class)
                .isEqualTo(emptyGroup.getName());

        response.path("getGroup.description")
                .valueIsNull();
    }

    // ============================================================
    // 4. Retrieve only selected attributes
    // ============================================================

    @Test
    void shouldReturnOnlyRequestedGroupAttributes() {

        String document = """
                query GroupName($groupId: ID!) {
                    getGroup(groupId: $groupId) {
                        name
                    }
                }
                """;

        GraphQlTester.Response response = graphQlTester
                .document(document)
                .variable(
                        "groupId",
                        primaryGroup.getId().toString())
                .execute();

        response.errors().verify();

        Map<?, ?> group = response
                .path("getGroup")
                .entity(Map.class)
                .get();

        assertEquals(Set.of("name"), group.keySet());

        assertEquals(primaryGroup.getName(), group.get("name"));

        assertFalse(group.containsKey("events"));
    }

    // ============================================================
    // 5. Return an empty event collection
    // ============================================================

    @Test
    void shouldReturnEmptyListForGroupWithoutEvents() {

        GraphQlTester.Response response = graphQlTester
                .document(GET_GROUP_EVENTS)
                .variable(
                        "groupId",
                        emptyGroup.getId().toString())
                .execute();

        response.errors().verify();

        List<?> events = response
                .path("getGroup.events")
                .entityList(Map.class)
                .get();

        assertNotNull(events);

        assertTrue(
                events.isEmpty(),
                "A group without events must return an empty list");
    }

    // ============================================================
    // 6. Retrieve associated events
    // ============================================================

    @Test
    void shouldRetrieveEventsBelongingToGroup() {

        EventDto first = createTestEvent(
                primaryGroup,
                "First Event");

        EventDto second = createTestEvent(
                primaryGroup,
                "Second Event");

        List<String> eventIds = retrieveEventIds(
                primaryGroup,
                0,
                10);

        assertEquals(2, eventIds.size());

        assertTrue(eventIds.contains(
                first.getId().toString()));

        assertTrue(eventIds.contains(
                second.getId().toString()));
    }

    // ============================================================
    // 7. Prevent cross-group event leakage
    // ============================================================

    @Test
    void shouldExcludeEventsBelongingToOtherGroups() {

        EventDto primaryEvent = createTestEvent(
                primaryGroup,
                "Primary Event");

        EventDto secondaryEvent = createTestEvent(
                secondaryGroup,
                "Secondary Event");

        List<String> primaryIds = retrieveEventIds(
                primaryGroup,
                0,
                10);

        List<String> secondaryIds = retrieveEventIds(
                secondaryGroup,
                0,
                10);

        assertEquals(1, primaryIds.size());

        assertEquals(1, secondaryIds.size());

        assertTrue(primaryIds.contains(
                primaryEvent.getId().toString()));

        assertFalse(primaryIds.contains(
                secondaryEvent.getId().toString()));

        assertTrue(secondaryIds.contains(
                secondaryEvent.getId().toString()));

        assertFalse(secondaryIds.contains(
                primaryEvent.getId().toString()));
    }

    // ============================================================
    // 8. Retrieve the group associated with an event
    // ============================================================

    @Test
    void shouldRetrieveGroupAssociatedWithEvent() {

        EventDto event = createTestEvent(
                primaryGroup,
                "Relationship Event");

        GraphQlTester.Response response = graphQlTester
                .document(GET_EVENT_GROUP)
                .variable(
                        "eventId",
                        event.getId().toString())
                .execute();

        response.errors().verify();

        response.path("getEvent.id")
                .entity(String.class)
                .isEqualTo(event.getId().toString());

        response.path("getEvent.groupId")
                .entity(String.class)
                .isEqualTo(primaryGroup.getId().toString());

        response.path("getEvent.group.id")
                .entity(String.class)
                .isEqualTo(primaryGroup.getId().toString());

        response.path("getEvent.group.name")
                .entity(String.class)
                .isEqualTo(primaryGroup.getName());

        response.path("getEvent.group.description")
                .entity(String.class)
                .isEqualTo(primaryGroup.getDescription());
    }

    // ============================================================
    // 9. Verify bidirectional relationships
    // ============================================================

    @Test
    void shouldResolveBidirectionalGroupEventRelationships() {

        EventDto event = createTestEvent(
                primaryGroup,
                "Nested Event");

        String document = """
                query NestedGroup($groupId: ID!) {
                    getGroup(groupId: $groupId) {
                        id
                        name
                        events {
                            id
                            title
                            group {
                                id
                                name
                            }
                        }
                    }
                }
                """;

        GraphQlTester.Response response = graphQlTester
                .document(document)
                .variable(
                        "groupId",
                        primaryGroup.getId().toString())
                .execute();

        response.errors().verify();

        response.path("getGroup.events[0].id")
                .entity(String.class)
                .isEqualTo(event.getId().toString());

        response.path("getGroup.events[0].group.id")
                .entity(String.class)
                .isEqualTo(primaryGroup.getId().toString());

        response.path("getGroup.events[0].group.name")
                .entity(String.class)
                .isEqualTo(primaryGroup.getName());
    }

    // ============================================================
    // 10. Verify default pagination
    // ============================================================

    @Test
    void shouldReturnFirstTenEventsByDefault() {

        List<EventDto> created = createNumberedEvents(
                primaryGroup,
                12);

        GraphQlTester.Response response = graphQlTester
                .document(GET_GROUP_EVENTS)
                .variable(
                        "groupId",
                        primaryGroup.getId().toString())
                .execute();

        response.errors().verify();

        List<String> eventIds = response
                .path("getGroup.events[*].id")
                .entityList(String.class)
                .get();

        List<String> expected = created.stream()
                .limit(10)
                .map(event -> event.getId().toString())
                .toList();

        assertEquals(10, eventIds.size());

        assertEquals(expected, eventIds);
    }

    // ============================================================
    // 11. Verify custom page size
    // ============================================================

    @Test
    void shouldRespectCustomPageSize() {

        List<EventDto> created = createNumberedEvents(
                primaryGroup,
                8);

        List<String> eventIds = retrieveEventIds(
                primaryGroup,
                0,
                3);

        assertEquals(3, eventIds.size());

        assertEquals(
                created.get(0).getId().toString(),
                eventIds.get(0));

        assertEquals(
                created.get(2).getId().toString(),
                eventIds.get(2));
    }

    // ============================================================
    // 12. Retrieve the second page
    // ============================================================

    @Test
    void shouldRetrieveCorrectSecondPage() {

        List<EventDto> created = createNumberedEvents(
                primaryGroup,
                8);

        List<String> firstPage = retrieveEventIds(
                primaryGroup,
                0,
                3);

        List<String> secondPage = retrieveEventIds(
                primaryGroup,
                1,
                3);

        List<String> expected = created.stream()
                .skip(3)
                .limit(3)
                .map(event -> event.getId().toString())
                .toList();

        assertEquals(3, secondPage.size());

        assertEquals(expected, secondPage);

        assertTrue(
                secondPage.stream().noneMatch(firstPage::contains),
                "Different pages must not contain duplicate events");
    }

    // ============================================================
    // 13. Return an empty page beyond available events
    // ============================================================

    @Test
    void shouldReturnEmptyPageBeyondAvailableEvents() {

        createNumberedEvents(primaryGroup, 3);

        GraphQlTester.Response response = requestEventPage(
                primaryGroup,
                100,
                10);

        response.errors().verify();

        List<?> events = response
                .path("getGroup.events")
                .entityList(Map.class)
                .get();

        assertNotNull(events);

        assertTrue(events.isEmpty());
    }

    // ============================================================
    // 14. Accept the maximum page size
    // ============================================================

    @Test
    void shouldAcceptMaximumPageSizeOfFifty() {

        List<EventDto> created = createNumberedEvents(
                primaryGroup,
                51);

        List<String> firstPage = retrieveEventIds(
                primaryGroup,
                0,
                50);

        List<String> secondPage = retrieveEventIds(
                primaryGroup,
                1,
                50);

        assertEquals(50, firstPage.size());

        assertEquals(1, secondPage.size());

        assertEquals(
                created.get(50).getId().toString(),
                secondPage.get(0));

        assertFalse(firstPage.contains(secondPage.get(0)));
    }

    // ============================================================
    // 15. Verify alphabetical sorting
    // ============================================================

    @Test
    void shouldSortGroupEventsAlphabeticallyByTitle() {

        createTestEvent(primaryGroup, "Zulu Event");
        createTestEvent(primaryGroup, "Alpha Event");
        createTestEvent(primaryGroup, "Charlie Event");
        createTestEvent(primaryGroup, "Bravo Event");

        GraphQlTester.Response response = requestEventPage(
                primaryGroup,
                0,
                10);

        response.errors().verify();

        List<String> titles = response
                .path("getGroup.events[*].title")
                .entityList(String.class)
                .get();

        assertEquals(
                List.of(
                        "Alpha Event",
                        "Bravo Event",
                        "Charlie Event",
                        "Zulu Event"),
                titles);
    }

    // ============================================================
    // 16. Verify stable pagination with duplicate event titles
    // ============================================================

    @Test
    void shouldMaintainStablePaginationForDuplicateTitles() {

        for (int i = 0; i < 6; i++) {
            createTestEvent(primaryGroup, "Duplicate Title");
        }

        List<String> firstPage = retrieveEventIds(
                primaryGroup,
                0,
                3);

        List<String> secondPage = retrieveEventIds(
                primaryGroup,
                1,
                3);

        List<String> repeatedFirstPage = retrieveEventIds(
                primaryGroup,
                0,
                3);

        List<String> repeatedSecondPage = retrieveEventIds(
                primaryGroup,
                1,
                3);

        List<String> fullPage = retrieveEventIds(
                primaryGroup,
                0,
                6);

        assertEquals(3, firstPage.size());

        assertEquals(3, secondPage.size());

        assertEquals(firstPage, repeatedFirstPage);

        assertEquals(secondPage, repeatedSecondPage);

        List<String> combined = new ArrayList<>(firstPage);

        combined.addAll(secondPage);

        assertEquals(6, new HashSet<>(combined).size());

        assertEquals(fullPage, combined);

        Set<String> expectedIds = new HashSet<>();

        for (UUID id : createdEventIds) {
            expectedIds.add(id.toString());
        }

        assertEquals(expectedIds, new HashSet<>(combined));
    }

    // ============================================================
    // 17. Preserve cancelled event visibility
    // ============================================================

    @Test
    void shouldIncludeCancelledEventsInGroupEvents() {

        EventDto event = createTestEvent(
                primaryGroup,
                "Cancelled Group Event");

        eventService.cancelEvent(event.getId());

        GraphQlTester.Response response = requestEventPage(
                primaryGroup,
                0,
                10);

        response.errors().verify();

        response.path("getGroup.events[0].id")
                .entity(String.class)
                .isEqualTo(event.getId().toString());

        response.path("getGroup.events[0].status")
                .entity(String.class)
                .isEqualTo("CANCELLED");

        response.path("getGroup.events[0].groupId")
                .entity(String.class)
                .isEqualTo(primaryGroup.getId().toString());
    }

    // ============================================================
    // 18. Reject negative page numbers
    // ============================================================

    @Test
    void shouldRejectNegativePageNumber() {

        assertPaginationError(
                -1,
                10,
                "Page number must be zero or greater");
    }

    // ============================================================
    // 19. Reject zero page size
    // ============================================================

    @Test
    void shouldRejectZeroPageSize() {

        assertPaginationError(
                0,
                0,
                "Page size must be between 1 and 50");
    }

    // ============================================================
    // 20. Reject negative page size
    // ============================================================

    @Test
    void shouldRejectNegativePageSize() {

        assertPaginationError(
                0,
                -1,
                "Page size must be between 1 and 50");
    }

    // ============================================================
    // 21. Reject page size above fifty
    // ============================================================

    @Test
    void shouldRejectPageSizeAboveFifty() {

        assertPaginationError(
                0,
                51,
                "Page size must be between 1 and 50");
    }

    // ============================================================
    // 22. Reject pagination offset overflow
    // ============================================================

    @Test
    void shouldRejectPaginationOffsetOverflow() {

        assertPaginationError(
                Integer.MAX_VALUE,
                50,
                "Requested page is too large");
    }

    // ============================================================
    // 23. Reject nonexistent groups
    // ============================================================

    @Test
    void shouldReturnNotFoundForNonexistentGroup() {

        UUID missingId = UUID.randomUUID();

        GraphQlTester.Response response = graphQlTester
                .document(GET_GROUP)
                .variable("groupId", missingId.toString())
                .execute();

        response.errors().satisfy(errors -> {

            assertEquals(1, errors.size());

            ResponseError error = errors.get(0);

            assertEquals(
                    "NOT_FOUND",
                    String.valueOf(error.getErrorType()));

            assertTrue(
                    error.getMessage().contains(missingId.toString()));

            assertEquals("getGroup", error.getPath());
        });

        response.path("getGroup").valueIsNull();
    }

    // ============================================================
    // 24. Regression test for invalid group UUID handling
    // ============================================================

    @Test
    void shouldReturnBadRequestForInvalidGroupUuid() {

        GraphQlTester.Response response = graphQlTester
                .document(GET_GROUP)
                .variable("groupId", "abc")
                .execute();

        response.errors().satisfy(errors -> {

            assertEquals(1, errors.size());

            ResponseError error = errors.get(0);

            assertEquals(
                    "BAD_REQUEST",
                    String.valueOf(error.getErrorType()));

            assertEquals(
                    "Invalid argument value or format",
                    error.getMessage());

            assertEquals("getGroup", error.getPath());

            assertFalse(
                    error.getMessage().contains("INTERNAL_ERROR"));

            assertFalse(
                    error.getMessage().contains("org.springframework"));

            assertFalse(
                    error.getMessage().contains("java.lang"));
        });

        response.path("getGroup").valueIsNull();
    }

    // ============================================================
    // 25. Preserve valid data in partial responses
    // ============================================================

    @Test
    void shouldPreserveValidDataWhenAnotherGroupIsMissing() {

        String document = """
                query PartialGroups(
                    $missingId: ID!
                    $validId: ID!
                ) {
                    missingGroup: getGroup(groupId: $missingId) {
                        id
                    }

                    validGroup: getGroup(groupId: $validId) {
                        id
                        name
                    }

                    allGroups: getGroups {
                        id
                    }
                }
                """;

        GraphQlTester.Response response = graphQlTester
                .document(document)
                .variable("missingId", UUID.randomUUID().toString())
                .variable("validId", primaryGroup.getId().toString())
                .execute();

        response.errors().satisfy(errors -> {

            assertEquals(1, errors.size());

            ResponseError error = errors.get(0);

            assertEquals(
                    "NOT_FOUND",
                    String.valueOf(error.getErrorType()));

            assertEquals("missingGroup", error.getPath());
        });

        response.path("missingGroup").valueIsNull();

        response.path("validGroup.id")
                .entity(String.class)
                .isEqualTo(primaryGroup.getId().toString());

        response.path("validGroup.name")
                .entity(String.class)
                .isEqualTo(primaryGroup.getName());

        List<String> allIds = response
                .path("allGroups[*].id")
                .entityList(String.class)
                .get();

        assertTrue(allIds.contains(
                primaryGroup.getId().toString()));

        assertTrue(allIds.contains(
                secondaryGroup.getId().toString()));
    }

    // ============================================================
    // Helper methods
    // ============================================================

    private GraphQlTester.Response requestEventPage(
            GroupDto group,
            int page,
            int size) {

        return graphQlTester
                .document(GET_PAGINATED_EVENTS)
                .variable("groupId", group.getId().toString())
                .variable("page", page)
                .variable("size", size)
                .execute();
    }

    private List<String> retrieveEventIds(
            GroupDto group,
            int page,
            int size) {

        GraphQlTester.Response response = requestEventPage(
                group,
                page,
                size);

        response.errors().verify();

        return response
                .path("getGroup.events[*].id")
                .entityList(String.class)
                .get();
    }

    private void assertPaginationError(
            int page,
            int size,
            String expectedMessage) {

        GraphQlTester.Response response = requestEventPage(
                primaryGroup,
                page,
                size);

        response.errors().satisfy(errors -> {

            assertEquals(1, errors.size());

            ResponseError error = errors.get(0);

            assertEquals(
                    "BAD_REQUEST",
                    String.valueOf(error.getErrorType()));

            assertEquals(
                    expectedMessage,
                    error.getMessage());

            assertEquals(
                    "getGroup.events",
                    error.getPath());
        });

        // A non-null events field propagates its error
        // to the nullable parent group.
        response.path("getGroup").valueIsNull();
    }
}