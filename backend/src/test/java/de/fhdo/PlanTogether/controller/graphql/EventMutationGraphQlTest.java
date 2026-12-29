package de.fhdo.PlanTogether.controller.graphql;

import de.fhdo.PlanTogether.dto.event.EventDto;
import de.fhdo.PlanTogether.dto.group.GroupDto;
import de.fhdo.PlanTogether.entities.event.EventStatus;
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
class EventMutationGraphQlTest {

    // ============================================================
    // GraphQL mutation documents
    // ============================================================

    private static final String CREATE_EVENT = """
            mutation CreateEvent($groupId: ID!, $input: EventInput!) {
                createEvent(groupId: $groupId, input: $input) {
                    id
                    groupId
                    title
                    description
                    location
                    startDate
                    endDate
                    status
                    group {
                        id
                        name
                    }
                }
            }
            """;

    private static final String UPDATE_EVENT = """
            mutation UpdateEvent($eventId: ID!, $input: EventInput!) {
                updateEvent(eventId: $eventId, input: $input) {
                    id
                    groupId
                    title
                    description
                    location
                    startDate
                    endDate
                    status
                    group {
                        id
                        name
                    }
                }
            }
            """;

    private static final String CANCEL_EVENT = """
            mutation CancelEvent($eventId: ID!) {
                cancelEvent(eventId: $eventId) {
                    id
                    groupId
                    title
                    description
                    location
                    startDate
                    endDate
                    status
                }
            }
            """;

    private static final String EVENT_VISIBILITY = """
            query EventVisibility($eventId: ID!, $groupId: ID!) {
                getEvent(eventId: $eventId) {
                    id
                    status
                }

                allEvents: getEvents {
                    id
                }

                upcomingEvents: getEvents(upcoming: true) {
                    id
                }

                getGroup(groupId: $groupId) {
                    id
                    events {
                        id
                        status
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
    private EventService eventService;

    @Autowired
    private GroupService groupService;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private GroupRepository groupRepository;

    // ============================================================
    // Test data
    // ============================================================

    private GroupDto testGroup;

    private LocalDateTime startDate;
    private LocalDateTime endDate;

    @BeforeEach
    void setUp() {

        testGroup = groupService.createGroup(
                "Event Mutation Test " + UUID.randomUUID(),
                "Dedicated group for GraphQL mutation tests");

        startDate = LocalDateTime.now()
                .plusDays(10)
                .withHour(10)
                .withMinute(0)
                .withSecond(0)
                .withNano(0);

        endDate = startDate.plusHours(2);
    }

    @AfterEach
    void cleanUp() {

        if (testGroup != null) {

            // Remove all events created inside this test group.
            eventRepository.deleteAll(
                    eventRepository.findByGroupId(testGroup.getId()));

            groupRepository.deleteById(testGroup.getId());
        }
    }

    // ============================================================
    // Event creation
    // ============================================================

    @Test
    void shouldCreateScheduledEvent() {

        GraphQlTester.Response response = createEvent(
                validEventInput());

        response.errors().verify();

        String id = response.path("createEvent.id")
                .entity(String.class)
                .get();

        assertNotNull(UUID.fromString(id));

        response.path("createEvent.title")
                .entity(String.class)
                .isEqualTo("GraphQL Study Session");

        response.path("createEvent.description")
                .entity(String.class)
                .isEqualTo("Prepare for the university exam");

        response.path("createEvent.location")
                .entity(String.class)
                .isEqualTo("University Library");

        response.path("createEvent.status")
                .entity(String.class)
                .isEqualTo("ACTIVE");

        response.path("createEvent.groupId")
                .entity(String.class)
                .isEqualTo(testGroup.getId().toString());

        String actualStart = response.path("createEvent.startDate")
                .entity(String.class)
                .get();

        String actualEnd = response.path("createEvent.endDate")
                .entity(String.class)
                .get();

        assertEquals(startDate, LocalDateTime.parse(actualStart));
        assertEquals(endDate, LocalDateTime.parse(actualEnd));
    }

    @Test
    void shouldPersistCreatedEvent() {

        GraphQlTester.Response response = createEvent(
                validEventInput());

        response.errors().verify();

        UUID eventId = UUID.fromString(
                response.path("createEvent.id")
                        .entity(String.class)
                        .get());

        EventDto persisted = eventService.getEvent(eventId);

        assertEquals(eventId, persisted.getId());
        assertEquals(testGroup.getId(), persisted.getGroupId());
        assertEquals("GraphQL Study Session", persisted.getTitle());
        assertEquals("University Library", persisted.getLocation());
        assertEquals(startDate, persisted.getStartDate());
        assertEquals(endDate, persisted.getEndDate());
        assertEquals(EventStatus.ACTIVE, persisted.getStatus());

        assertEquals(1, countGroupEvents());
    }

    @Test
    void shouldCreateEventWithOnlyTitle() {

        Map<String, Object> input = Map.of(
                "title", "Unscheduled Study Session");

        GraphQlTester.Response response = createEvent(input);

        response.errors().verify();

        response.path("createEvent.title")
                .entity(String.class)
                .isEqualTo("Unscheduled Study Session");

        response.path("createEvent.description").valueIsNull();
        response.path("createEvent.location").valueIsNull();
        response.path("createEvent.startDate").valueIsNull();
        response.path("createEvent.endDate").valueIsNull();

        response.path("createEvent.status")
                .entity(String.class)
                .isEqualTo("ACTIVE");

        assertEquals(1, countGroupEvents());
    }

    @Test
    void shouldTrimTitleDuringCreation() {

        GraphQlTester.Response response = createEvent(
                Map.of("title", "   Study Session   "));

        response.errors().verify();

        response.path("createEvent.title")
                .entity(String.class)
                .isEqualTo("Study Session");
    }

    @Test
    void shouldReturnAssociatedGroupAfterCreation() {

        GraphQlTester.Response response = createEvent(
                validEventInput());

        response.errors().verify();

        response.path("createEvent.group.id")
                .entity(String.class)
                .isEqualTo(testGroup.getId().toString());

        response.path("createEvent.group.name")
                .entity(String.class)
                .isEqualTo(testGroup.getName());
    }

    @Test
    void shouldAcceptMaximumFieldLengthsDuringCreation() {

        Map<String, Object> input = Map.of(
                "title", "T".repeat(160),
                "description", "D".repeat(2000),
                "location", "L".repeat(255));

        GraphQlTester.Response response = createEvent(input);

        response.errors().verify();

        response.path("createEvent.title")
                .entity(String.class)
                .isEqualTo("T".repeat(160));

        response.path("createEvent.description")
                .entity(String.class)
                .isEqualTo("D".repeat(2000));

        response.path("createEvent.location")
                .entity(String.class)
                .isEqualTo("L".repeat(255));

        assertEquals(1, countGroupEvents());
    }

    @Test
    void shouldIncludeNewScheduledEventInUpcomingEvents() {

        GraphQlTester.Response response = createEvent(
                validEventInput());

        response.errors().verify();

        String eventId = response.path("createEvent.id")
                .entity(String.class)
                .get();

        assertTrue(retrieveUpcomingIds().contains(eventId));
    }

    @Test
    void shouldExcludeNewUnscheduledEventFromUpcomingEvents() {

        GraphQlTester.Response response = createEvent(
                Map.of("title", "Unscheduled Event"));

        response.errors().verify();

        String eventId = response.path("createEvent.id")
                .entity(String.class)
                .get();

        assertFalse(retrieveUpcomingIds().contains(eventId));
    }

    // ============================================================
    // Shared business validation
    // ============================================================

    private static Stream<Arguments> invalidEventInputs() {

        return Stream.of(

                Arguments.of(
                        "Empty title",
                        Map.of("title", "")),

                Arguments.of(
                        "Whitespace-only title",
                        Map.of("title", "   ")),

                Arguments.of(
                        "Title exceeds 160 characters",
                        Map.of("title", "T".repeat(161))),

                Arguments.of(
                        "Description exceeds 2000 characters",
                        Map.of(
                                "title", "Invalid description",
                                "description", "D".repeat(2001))),

                Arguments.of(
                        "Location exceeds 255 characters",
                        Map.of(
                                "title", "Invalid location",
                                "location", "L".repeat(256))),

                Arguments.of(
                        "End date before start date",
                        Map.of(
                                "title", "Invalid dates",
                                "startDate", "2030-01-10T14:00:00",
                                "endDate", "2030-01-10T10:00:00")),

                Arguments.of(
                        "Equal start and end dates",
                        Map.of(
                                "title", "Equal dates",
                                "startDate", "2030-01-10T10:00:00",
                                "endDate", "2030-01-10T10:00:00")),

                Arguments.of(
                        "Missing end date",
                        Map.of(
                                "title", "Missing end date",
                                "startDate", "2030-01-10T10:00:00")),

                Arguments.of(
                        "Missing start date",
                        Map.of(
                                "title", "Missing start date",
                                "endDate", "2030-01-10T12:00:00"))
        );
    }

    @ParameterizedTest(name = "Creation rejects {0}")
    @MethodSource("invalidEventInputs")
    void shouldRejectInvalidEventCreation(
            String scenario,
            Map<String, Object> input) {

        int countBefore = countGroupEvents();

        GraphQlTester.Response response = createEvent(input);

        assertBusinessError(
                response,
                "BAD_REQUEST",
                "createEvent");

        assertEquals(
                countBefore,
                countGroupEvents(),
                scenario);
    }

    @ParameterizedTest(name = "Update rejects {0}")
    @MethodSource("invalidEventInputs")
    void shouldRejectInvalidEventUpdate(
            String scenario,
            Map<String, Object> input) {

        EventDto original = createExistingEvent();

        GraphQlTester.Response response = updateEvent(
                original.getId().toString(),
                input);

        assertBusinessError(
                response,
                "BAD_REQUEST",
                "updateEvent");

        EventDto unchanged = eventService.getEvent(
                original.getId());

        assertEventInformationEquals(original, unchanged);

        assertEquals(
                EventStatus.ACTIVE,
                unchanged.getStatus(),
                scenario);

        assertEquals(1, countGroupEvents());
    }

    // ============================================================
    // GraphQL input validation
    // ============================================================

    @Test
    void shouldRejectMissingTitleDuringCreation() {

        GraphQlTester.Response response = createEvent(
                Map.of("description", "Missing title"));

        assertInputRejected(response);

        assertEquals(0, countGroupEvents());
    }

    @Test
    void shouldRejectNullTitleDuringCreation() {

        Map<String, Object> input = new HashMap<>();

        input.put("title", null);

        GraphQlTester.Response response = createEvent(input);

        assertInputRejected(response);

        assertEquals(0, countGroupEvents());
    }

    @Test
    void shouldRejectDirectStatusAssignment() {

        GraphQlTester.Response response = createEvent(
                Map.of(
                        "title", "Forbidden status",
                        "status", "CANCELLED"));

        assertInputRejected(response);

        assertEquals(0, countGroupEvents());
    }

    @Test
    void shouldRejectClientAssignedEventId() {

        GraphQlTester.Response response = createEvent(
                Map.of(
                        "title", "Forbidden identifier",
                        "id", UUID.randomUUID().toString()));

        assertInputRejected(response);

        assertEquals(0, countGroupEvents());
    }

    @Test
    void shouldRejectMalformedDateTime() {

        Map<String, Object> input = validEventInput();

        input.put("startDate", "not-a-date");

        GraphQlTester.Response response = createEvent(input);

        assertInputRejected(response);

        assertEquals(0, countGroupEvents());
    }

    // ============================================================
    // Event updates
    // ============================================================

    @Test
    void shouldFullyUpdateExistingEvent() {

        EventDto original = createExistingEvent();

        LocalDateTime updatedStart = startDate.plusDays(5);
        LocalDateTime updatedEnd = updatedStart.plusHours(3);

        Map<String, Object> input = Map.of(
                "title", "Updated Study Session",
                "description", "Updated description",
                "location", "Room 201",
                "startDate", updatedStart.toString(),
                "endDate", updatedEnd.toString());

        GraphQlTester.Response response = updateEvent(
                original.getId().toString(),
                input);

        response.errors().verify();

        response.path("updateEvent.id")
                .entity(String.class)
                .isEqualTo(original.getId().toString());

        response.path("updateEvent.title")
                .entity(String.class)
                .isEqualTo("Updated Study Session");

        response.path("updateEvent.location")
                .entity(String.class)
                .isEqualTo("Room 201");

        response.path("updateEvent.status")
                .entity(String.class)
                .isEqualTo("ACTIVE");

        EventDto persisted = eventService.getEvent(
                original.getId());

        assertEquals("Updated Study Session", persisted.getTitle());
        assertEquals("Updated description", persisted.getDescription());
        assertEquals("Room 201", persisted.getLocation());
        assertEquals(updatedStart, persisted.getStartDate());
        assertEquals(updatedEnd, persisted.getEndDate());
        assertEquals(original.getGroupId(), persisted.getGroupId());

        assertEquals(1, countGroupEvents());
    }

    @Test
    void shouldPreserveGroupRelationshipDuringUpdate() {

        EventDto original = createExistingEvent();

        GraphQlTester.Response response = updateEvent(
                original.getId().toString(),
                Map.of("title", "Updated Event"));

        response.errors().verify();

        response.path("updateEvent.groupId")
                .entity(String.class)
                .isEqualTo(testGroup.getId().toString());

        response.path("updateEvent.group.id")
                .entity(String.class)
                .isEqualTo(testGroup.getId().toString());

        response.path("updateEvent.group.name")
                .entity(String.class)
                .isEqualTo(testGroup.getName());

        assertEquals(
                testGroup.getId(),
                eventService.getEvent(original.getId()).getGroupId());
    }

    @Test
    void shouldClearOmittedOptionalAttributesDuringFullUpdate() {

        EventDto original = createExistingEvent();

        GraphQlTester.Response response = updateEvent(
                original.getId().toString(),
                Map.of("title", "Minimal Updated Event"));

        response.errors().verify();

        response.path("updateEvent.description").valueIsNull();
        response.path("updateEvent.location").valueIsNull();
        response.path("updateEvent.startDate").valueIsNull();
        response.path("updateEvent.endDate").valueIsNull();

        EventDto persisted = eventService.getEvent(
                original.getId());

        assertEquals("Minimal Updated Event", persisted.getTitle());

        assertNull(persisted.getDescription());
        assertNull(persisted.getLocation());
        assertNull(persisted.getStartDate());
        assertNull(persisted.getEndDate());

        assertEquals(EventStatus.ACTIVE, persisted.getStatus());
    }

    @Test
    void shouldTrimTitleDuringUpdate() {

        EventDto original = createExistingEvent();

        GraphQlTester.Response response = updateEvent(
                original.getId().toString(),
                Map.of("title", "   Updated Title   "));

        response.errors().verify();

        response.path("updateEvent.title")
                .entity(String.class)
                .isEqualTo("Updated Title");
    }

    @Test
    void shouldAcceptMaximumFieldLengthsDuringUpdate() {

        EventDto original = createExistingEvent();

        Map<String, Object> input = Map.of(
                "title", "T".repeat(160),
                "description", "D".repeat(2000),
                "location", "L".repeat(255));

        GraphQlTester.Response response = updateEvent(
                original.getId().toString(),
                input);

        response.errors().verify();

        EventDto persisted = eventService.getEvent(
                original.getId());

        assertEquals(160, persisted.getTitle().length());
        assertEquals(2000, persisted.getDescription().length());
        assertEquals(255, persisted.getLocation().length());
    }

    @Test
    void shouldPreserveDataWhenRepeatingIdenticalUpdate() {

        EventDto original = createExistingEvent();

        Map<String, Object> input = validEventInput();

        input.put("title", "Repeated Update");

        GraphQlTester.Response firstResponse = updateEvent(
                original.getId().toString(),
                input);

        firstResponse.errors().verify();

        EventDto firstUpdate = eventService.getEvent(
                original.getId());

        GraphQlTester.Response secondResponse = updateEvent(
                original.getId().toString(),
                input);

        secondResponse.errors().verify();

        EventDto secondUpdate = eventService.getEvent(
                original.getId());

        assertEventInformationEquals(firstUpdate, secondUpdate);

        assertEquals(
                firstUpdate.getStatus(),
                secondUpdate.getStatus());

        assertEquals(1, countGroupEvents());
    }

    @Test
    void shouldRejectGroupReassignmentDuringUpdate() {

        EventDto original = createExistingEvent();

        Map<String, Object> input = Map.of(
                "title", "Forbidden group change",
                "groupId", UUID.randomUUID().toString());

        GraphQlTester.Response response = updateEvent(
                original.getId().toString(),
                input);

        assertInputRejected(response);

        EventDto persisted = eventService.getEvent(
                original.getId());

        assertEventInformationEquals(original, persisted);
    }

    @Test
    void shouldRejectDirectStatusModificationDuringUpdate() {

        EventDto original = createExistingEvent();

        GraphQlTester.Response response = updateEvent(
                original.getId().toString(),
                Map.of(
                        "title", "Forbidden status change",
                        "status", "CANCELLED"));

        assertInputRejected(response);

        EventDto persisted = eventService.getEvent(
                original.getId());

        assertEquals(EventStatus.ACTIVE, persisted.getStatus());

        assertEventInformationEquals(original, persisted);
    }

    // ============================================================
    // Event cancellation
    // ============================================================

    @Test
    void shouldCancelActiveEvent() {

        EventDto original = createExistingEvent();

        GraphQlTester.Response response = cancelEvent(
                original.getId().toString());

        response.errors().verify();

        response.path("cancelEvent.id")
                .entity(String.class)
                .isEqualTo(original.getId().toString());

        response.path("cancelEvent.status")
                .entity(String.class)
                .isEqualTo("CANCELLED");

        EventDto persisted = eventService.getEvent(
                original.getId());

        assertEquals(EventStatus.CANCELLED, persisted.getStatus());

        assertEquals(1, countGroupEvents());
    }

    @Test
    void shouldPreserveEventInformationDuringCancellation() {

        EventDto original = createExistingEvent();

        GraphQlTester.Response response = cancelEvent(
                original.getId().toString());

        response.errors().verify();

        EventDto cancelled = eventService.getEvent(
                original.getId());

        assertEventInformationEquals(original, cancelled);

        assertEquals(EventStatus.CANCELLED, cancelled.getStatus());
    }

    @Test
    void shouldAllowRepeatedCancellationWithoutChangingData() {

        EventDto original = createExistingEvent();

        cancelEvent(original.getId().toString())
                .errors()
                .verify();

        EventDto firstCancellation = eventService.getEvent(
                original.getId());

        GraphQlTester.Response repeated = cancelEvent(
                original.getId().toString());

        repeated.errors().verify();

        repeated.path("cancelEvent.status")
                .entity(String.class)
                .isEqualTo("CANCELLED");

        EventDto secondCancellation = eventService.getEvent(
                original.getId());

        assertEventInformationEquals(
                firstCancellation,
                secondCancellation);

        assertEquals(
                EventStatus.CANCELLED,
                secondCancellation.getStatus());

        assertEquals(1, countGroupEvents());
    }

    @Test
    void shouldRejectEditingCancelledEvent() {

        EventDto original = createExistingEvent();

        eventService.cancelEvent(original.getId());

        GraphQlTester.Response response = updateEvent(
                original.getId().toString(),
                Map.of("title", "Forbidden update"));

        response.errors().satisfy(errors -> {

            assertEquals(1, errors.size());

            ResponseError error = errors.get(0);

            assertEquals(
                    "CONFLICT",
                    String.valueOf(error.getErrorType()));

            assertEquals(
                    "Cancelled events cannot be edited",
                    error.getMessage());

            assertEquals("updateEvent", error.getPath());
        });

        response.path("updateEvent").valueIsNull();

        EventDto unchanged = eventService.getEvent(
                original.getId());

        assertEventInformationEquals(original, unchanged);

        assertEquals(EventStatus.CANCELLED, unchanged.getStatus());
    }

    @Test
    void shouldPreserveCancelledEventVisibility() {

        EventDto original = createExistingEvent();

        String eventId = original.getId().toString();

        assertTrue(retrieveUpcomingIds().contains(eventId));

        cancelEvent(eventId).errors().verify();

        GraphQlTester.Response response = graphQlTester
                .document(EVENT_VISIBILITY)
                .variable("eventId", eventId)
                .variable("groupId", testGroup.getId().toString())
                .execute();

        response.errors().verify();

        response.path("getEvent.status")
                .entity(String.class)
                .isEqualTo("CANCELLED");

        List<String> allIds = response
                .path("allEvents[*].id")
                .entityList(String.class)
                .get();

        List<String> upcomingIds = response
                .path("upcomingEvents[*].id")
                .entityList(String.class)
                .get();

        List<String> groupIds = response
                .path("getGroup.events[*].id")
                .entityList(String.class)
                .get();

        assertTrue(allIds.contains(eventId));

        assertFalse(upcomingIds.contains(eventId));

        assertTrue(groupIds.contains(eventId));

        response.path("getGroup.events[0].status")
                .entity(String.class)
                .isEqualTo("CANCELLED");
    }

    // ============================================================
    // Missing resources
    // ============================================================

    @Test
    void shouldRejectCreationForNonexistentGroup() {

        GraphQlTester.Response response = graphQlTester
                .document(CREATE_EVENT)
                .variable("groupId", UUID.randomUUID().toString())
                .variable("input", validEventInput())
                .execute();

        assertBusinessError(
                response,
                "NOT_FOUND",
                "createEvent");

        assertEquals(0, countGroupEvents());
    }

    @Test
    void shouldRejectUpdateForNonexistentEvent() {

        GraphQlTester.Response response = updateEvent(
                UUID.randomUUID().toString(),
                validEventInput());

        assertBusinessError(
                response,
                "NOT_FOUND",
                "updateEvent");

        assertEquals(0, countGroupEvents());
    }

    @Test
    void shouldRejectCancellationForNonexistentEvent() {

        GraphQlTester.Response response = cancelEvent(
                UUID.randomUUID().toString());

        assertBusinessError(
                response,
                "NOT_FOUND",
                "cancelEvent");

        assertEquals(0, countGroupEvents());
    }

    // ============================================================
    // Invalid UUID regression tests
    // ============================================================

    @Test
    void shouldRejectCreationWithInvalidGroupUuid() {

        GraphQlTester.Response response = graphQlTester
                .document(CREATE_EVENT)
                .variable("groupId", "abc")
                .variable("input", validEventInput())
                .execute();

        assertInvalidUuid(response, "createEvent");

        assertEquals(0, countGroupEvents());
    }

    @Test
    void shouldRejectUpdateWithInvalidEventUuid() {

        GraphQlTester.Response response = updateEvent(
                "abc",
                validEventInput());

        assertInvalidUuid(response, "updateEvent");
    }

    @Test
    void shouldRejectCancellationWithInvalidEventUuid() {

        GraphQlTester.Response response = cancelEvent("abc");

        assertInvalidUuid(response, "cancelEvent");
    }

    // ============================================================
    // Partial mutation responses
    // ============================================================

    @Test
    void shouldExecuteIndependentMutationAfterFailedMutation() {

        EventDto original = createExistingEvent();

        String document = """
                mutation PartialMutation(
                    $missingId: ID!
                    $validId: ID!
                    $input: EventInput!
                ) {
                    failed: updateEvent(
                        eventId: $missingId,
                        input: $input
                    ) {
                        id
                    }

                    successful: updateEvent(
                        eventId: $validId,
                        input: $input
                    ) {
                        id
                        title
                    }
                }
                """;

        GraphQlTester.Response response = graphQlTester
                .document(document)
                .variable("missingId", UUID.randomUUID().toString())
                .variable("validId", original.getId().toString())
                .variable(
                        "input",
                        Map.of("title", "Successful Partial Update"))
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
                .isEqualTo(original.getId().toString());

        response.path("successful.title")
                .entity(String.class)
                .isEqualTo("Successful Partial Update");

        EventDto persisted = eventService.getEvent(
                original.getId());

        assertEquals(
                "Successful Partial Update",
                persisted.getTitle());

        assertEquals(1, countGroupEvents());
    }

    // ============================================================
    // Helper methods
    // ============================================================

    private Map<String, Object> validEventInput() {

        Map<String, Object> input = new HashMap<>();

        input.put("title", "GraphQL Study Session");
        input.put("description", "Prepare for the university exam");
        input.put("location", "University Library");
        input.put("startDate", startDate.toString());
        input.put("endDate", endDate.toString());

        return input;
    }

    private EventDto createExistingEvent() {

        return eventService.createEvent(
                testGroup.getId(),
                "Original Event",
                "Original description",
                "Original location",
                startDate,
                endDate);
    }

    private GraphQlTester.Response createEvent(
            Map<String, Object> input) {

        return graphQlTester
                .document(CREATE_EVENT)
                .variable("groupId", testGroup.getId().toString())
                .variable("input", input)
                .execute();
    }

    private GraphQlTester.Response updateEvent(
            String eventId,
            Map<String, Object> input) {

        return graphQlTester
                .document(UPDATE_EVENT)
                .variable("eventId", eventId)
                .variable("input", input)
                .execute();
    }

    private GraphQlTester.Response cancelEvent(
            String eventId) {

        return graphQlTester
                .document(CANCEL_EVENT)
                .variable("eventId", eventId)
                .execute();
    }

    private int countGroupEvents() {

        return eventRepository
                .findByGroupId(testGroup.getId())
                .size();
    }

    private List<String> retrieveUpcomingIds() {

        String document = """
                query {
                    getEvents(upcoming: true) {
                        id
                    }
                }
                """;

        GraphQlTester.Response response = graphQlTester
                .document(document)
                .execute();

        response.errors().verify();

        return response
                .path("getEvents[*].id")
                .entityList(String.class)
                .get();
    }

    private void assertEventInformationEquals(
            EventDto expected,
            EventDto actual) {

        assertEquals(expected.getId(), actual.getId());

        assertEquals(expected.getGroupId(), actual.getGroupId());

        assertEquals(expected.getTitle(), actual.getTitle());

        assertEquals(
                expected.getDescription(),
                actual.getDescription());

        assertEquals(
                expected.getLocation(),
                actual.getLocation());

        assertEquals(
                expected.getStartDate(),
                actual.getStartDate());

        assertEquals(
                expected.getEndDate(),
                actual.getEndDate());
    }

    private void assertBusinessError(
            GraphQlTester.Response response,
            String expectedClassification,
            String expectedPath) {

        response.errors().satisfy(errors -> {

            assertEquals(1, errors.size());

            ResponseError error = errors.get(0);

            assertEquals(
                    expectedClassification,
                    String.valueOf(error.getErrorType()));

            assertEquals(expectedPath, error.getPath());

            assertNotNull(error.getMessage());

            assertFalse(error.getMessage().isBlank());
        });

        response.path(expectedPath).valueIsNull();
    }

    private void assertInvalidUuid(
            GraphQlTester.Response response,
            String expectedPath) {

        response.errors().satisfy(errors -> {

            assertEquals(1, errors.size());

            ResponseError error = errors.get(0);

            assertEquals(
                    "BAD_REQUEST",
                    String.valueOf(error.getErrorType()));

            assertEquals(
                    "Invalid argument value or format",
                    error.getMessage());

            assertEquals(expectedPath, error.getPath());

            assertFalse(
                    error.getMessage().contains("INTERNAL_ERROR"));
        });

        response.path(expectedPath).valueIsNull();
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
