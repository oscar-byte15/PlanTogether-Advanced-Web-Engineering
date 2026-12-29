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
class EventQueryGraphQlTest {

    // ============================================================
    // GraphQL documents
    // ============================================================

    private static final String GET_EVENT = """
            query GetEvent($eventId: ID!) {
                getEvent(eventId: $eventId) {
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

    private static final String GET_ALL_EVENTS = """
            query {
                getEvents {
                    id
                    title
                    status
                }
            }
            """;

    private static final String GET_FILTERED_EVENTS = """
            query GetEvents($upcoming: Boolean!) {
                getEvents(upcoming: $upcoming) {
                    id
                    title
                    startDate
                    endDate
                    status
                }
            }
            """;

    private static final String GET_UPCOMING_EVENTS = """
            query {
                getEvents(upcoming: true) {
                    id
                    title
                    startDate
                    status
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

    private EventDto futureEvent;
    private EventDto laterEvent;
    private EventDto pastEvent;
    private EventDto unscheduledEvent;
    private EventDto cancelledEvent;

    private LocalDateTime futureStart;
    private LocalDateTime futureEnd;

    private final List<UUID> createdEventIds = new ArrayList<>();

    // ============================================================
    // Setup and cleanup
    // ============================================================

    @BeforeEach
    void setUp() {

        String uniqueName = "GraphQL Query Test " + UUID.randomUUID();

        testGroup = groupService.createGroup(
                uniqueName,
                "Dedicated group for GraphQL event query tests");

        LocalDateTime referenceDate = LocalDateTime.now()
                .withHour(10)
                .withMinute(0)
                .withSecond(0)
                .withNano(0);

        futureStart = referenceDate.plusDays(10);
        futureEnd = futureStart.plusHours(2);

        futureEvent = createTestEvent(
                "Future Event",
                "Future event description",
                "University Library",
                futureStart,
                futureEnd);

        laterEvent = createTestEvent(
                "Later Event",
                "Later event description",
                "Room 201",
                referenceDate.plusDays(20),
                referenceDate.plusDays(20).plusHours(2));

        pastEvent = createTestEvent(
                "Past Event",
                "Past event description",
                "University",
                referenceDate.minusDays(10),
                referenceDate.minusDays(10).plusHours(2));

        unscheduledEvent = createTestEvent(
                "Unscheduled Event",
                null,
                null,
                null,
                null);

        EventDto eventToCancel = createTestEvent(
                "Cancelled Event",
                "Cancelled event description",
                "Dortmund",
                referenceDate.plusDays(15),
                referenceDate.plusDays(15).plusHours(2));

        cancelledEvent = eventService.cancelEvent(
                eventToCancel.getId());
    }

    @AfterEach
    void cleanUp() {

        // Delete only events created by this test.
        eventRepository.deleteAllById(createdEventIds);

        createdEventIds.clear();

        // Delete the dedicated test group after its events.
        if (testGroup != null) {
            groupRepository.deleteById(testGroup.getId());
        }
    }

    private EventDto createTestEvent(
            String title,
            String description,
            String location,
            LocalDateTime startDate,
            LocalDateTime endDate) {

        EventDto event = eventService.createEvent(
                testGroup.getId(),
                title,
                description,
                location,
                startDate,
                endDate);

        createdEventIds.add(event.getId());

        return event;
    }

    // ============================================================
    // 1. Retrieve all events
    // ============================================================

    @Test
    void shouldRetrieveAllEvents() {

        GraphQlTester.Response response = graphQlTester
                .document(GET_ALL_EVENTS)
                .execute();

        response.errors().verify();

        List<String> eventIds = response
                .path("getEvents[*].id")
                .entityList(String.class)
                .get();

        assertTrue(eventIds.contains(futureEvent.getId().toString()));

        assertTrue(eventIds.contains(laterEvent.getId().toString()));

        assertTrue(eventIds.contains(pastEvent.getId().toString()));

        assertTrue(eventIds.contains(
                unscheduledEvent.getId().toString()));

        assertTrue(eventIds.contains(
                cancelledEvent.getId().toString()));

        assertEquals(
                eventIds.size(),
                new HashSet<>(eventIds).size(),
                "The event collection must not contain duplicate IDs");
    }

    // ============================================================
    // 2. Retrieve individual event information
    // ============================================================

    @Test
    void shouldRetrieveIndividualEvent() {

        GraphQlTester.Response response = graphQlTester
                .document(GET_EVENT)
                .variable("eventId", futureEvent.getId().toString())
                .execute();

        response.errors().verify();

        response.path("getEvent.id")
                .entity(String.class)
                .isEqualTo(futureEvent.getId().toString());

        response.path("getEvent.groupId")
                .entity(String.class)
                .isEqualTo(testGroup.getId().toString());

        response.path("getEvent.title")
                .entity(String.class)
                .isEqualTo("Future Event");

        response.path("getEvent.description")
                .entity(String.class)
                .isEqualTo("Future event description");

        response.path("getEvent.location")
                .entity(String.class)
                .isEqualTo("University Library");

        response.path("getEvent.status")
                .entity(String.class)
                .isEqualTo("ACTIVE");
    }

    // ============================================================
    // 3. Retrieve scheduled event dates
    // ============================================================

    @Test
    void shouldRetrieveScheduledEventDates() {

        GraphQlTester.Response response = graphQlTester
                .document(GET_EVENT)
                .variable("eventId", futureEvent.getId().toString())
                .execute();

        response.errors().verify();

        String startDate = response.path("getEvent.startDate")
                .entity(String.class)
                .get();

        String endDate = response.path("getEvent.endDate")
                .entity(String.class)
                .get();

        assertNotNull(startDate);
        assertNotNull(endDate);

        assertEquals(
                futureStart,
                LocalDateTime.parse(startDate));

        assertEquals(
                futureEnd,
                LocalDateTime.parse(endDate));
    }

    // ============================================================
    // 4. Retrieve an unscheduled event
    // ============================================================

    @Test
    void shouldRetrieveUnscheduledEvent() {

        GraphQlTester.Response response = graphQlTester
                .document(GET_EVENT)
                .variable(
                        "eventId",
                        unscheduledEvent.getId().toString())
                .execute();

        response.errors().verify();

        response.path("getEvent.id")
                .entity(String.class)
                .isEqualTo(unscheduledEvent.getId().toString());

        response.path("getEvent.title")
                .entity(String.class)
                .isEqualTo("Unscheduled Event");

        response.path("getEvent.startDate").valueIsNull();

        response.path("getEvent.endDate").valueIsNull();

        response.path("getEvent.description").valueIsNull();

        response.path("getEvent.location").valueIsNull();

        response.path("getEvent.status")
                .entity(String.class)
                .isEqualTo("ACTIVE");
    }

    // ============================================================
    // 5. Retrieve a cancelled event
    // ============================================================

    @Test
    void shouldRetrieveCancelledEvent() {

        GraphQlTester.Response response = graphQlTester
                .document(GET_EVENT)
                .variable(
                        "eventId",
                        cancelledEvent.getId().toString())
                .execute();

        response.errors().verify();

        response.path("getEvent.id")
                .entity(String.class)
                .isEqualTo(cancelledEvent.getId().toString());

        response.path("getEvent.title")
                .entity(String.class)
                .isEqualTo("Cancelled Event");

        response.path("getEvent.status")
                .entity(String.class)
                .isEqualTo("CANCELLED");
    }

    // ============================================================
    // 6. Include future active events
    // ============================================================

    @Test
    void shouldIncludeFutureActiveEventsInUpcomingResults() {

        List<String> eventIds = retrieveUpcomingEventIds();

        assertTrue(eventIds.contains(
                futureEvent.getId().toString()));

        assertTrue(eventIds.contains(
                laterEvent.getId().toString()));
    }

    // ============================================================
    // 7. Exclude past events
    // ============================================================

    @Test
    void shouldExcludePastEventsFromUpcomingResults() {

        List<String> eventIds = retrieveUpcomingEventIds();

        assertFalse(eventIds.contains(
                pastEvent.getId().toString()));
    }

    // ============================================================
    // 8. Exclude unscheduled events
    // ============================================================

    @Test
    void shouldExcludeUnscheduledEventsFromUpcomingResults() {

        List<String> eventIds = retrieveUpcomingEventIds();

        assertFalse(eventIds.contains(
                unscheduledEvent.getId().toString()));
    }

    // ============================================================
    // 9. Exclude cancelled events
    // ============================================================

    @Test
    void shouldExcludeCancelledEventsFromUpcomingResults() {

        List<String> eventIds = retrieveUpcomingEventIds();

        assertFalse(eventIds.contains(
                cancelledEvent.getId().toString()));
    }

    // ============================================================
    // 10. Verify chronological ordering
    // ============================================================

    @Test
    void shouldReturnUpcomingEventsInChronologicalOrder() {

        GraphQlTester.Response response = graphQlTester
                .document(GET_UPCOMING_EVENTS)
                .execute();

        response.errors().verify();

        List<String> startDates = response
                .path("getEvents[*].startDate")
                .entityList(String.class)
                .get();

        assertTrue(
                startDates.size() >= 2,
                "At least two upcoming test events are expected");

        for (int i = 1; i < startDates.size(); i++) {

            LocalDateTime previous = LocalDateTime.parse(
                    startDates.get(i - 1));

            LocalDateTime current = LocalDateTime.parse(
                    startDates.get(i));

            assertFalse(
                    current.isBefore(previous),
                    "Upcoming events must be ordered chronologically");
        }
    }

    // ============================================================
    // 11. Verify default filter behaviour
    // ============================================================

    @Test
    void shouldReturnAllEventsWhenUpcomingIsFalseOrOmitted() {

        GraphQlTester.Response defaultResponse = graphQlTester
                .document(GET_ALL_EVENTS)
                .execute();

        defaultResponse.errors().verify();

        GraphQlTester.Response explicitResponse = graphQlTester
                .document(GET_FILTERED_EVENTS)
                .variable("upcoming", false)
                .execute();

        explicitResponse.errors().verify();

        List<String> defaultIds = defaultResponse
                .path("getEvents[*].id")
                .entityList(String.class)
                .get();

        List<String> explicitIds = explicitResponse
                .path("getEvents[*].id")
                .entityList(String.class)
                .get();

        assertEquals(defaultIds.size(), explicitIds.size());

        assertEquals(
                new HashSet<>(defaultIds),
                new HashSet<>(explicitIds));

        assertTrue(explicitIds.contains(
                pastEvent.getId().toString()));

        assertTrue(explicitIds.contains(
                cancelledEvent.getId().toString()));
    }

    // ============================================================
    // 12. Verify selective attribute retrieval
    // ============================================================

    @Test
    void shouldReturnOnlyRequestedEventAttributes() {

        String document = """
                query GetEventTitle($eventId: ID!) {
                    getEvent(eventId: $eventId) {
                        title
                    }
                }
                """;

        GraphQlTester.Response response = graphQlTester
                .document(document)
                .variable("eventId", futureEvent.getId().toString())
                .execute();

        response.errors().verify();

        Map<?, ?> event = response
                .path("getEvent")
                .entity(Map.class)
                .get();

        assertEquals(Set.of("title"), event.keySet());

        assertEquals("Future Event", event.get("title"));
    }

    // ============================================================
    // 13. Verify GraphQL aliases
    // ============================================================

    @Test
    void shouldRetrieveAllAndUpcomingEventsUsingAliases() {

        String document = """
                query {
                    allEvents: getEvents {
                        id
                    }

                    upcomingEvents: getEvents(upcoming: true) {
                        id
                    }
                }
                """;

        GraphQlTester.Response response = graphQlTester
                .document(document)
                .execute();

        response.errors().verify();

        List<String> allIds = response
                .path("allEvents[*].id")
                .entityList(String.class)
                .get();

        List<String> upcomingIds = response
                .path("upcomingEvents[*].id")
                .entityList(String.class)
                .get();

        assertTrue(allIds.containsAll(upcomingIds));

        assertTrue(allIds.contains(
                cancelledEvent.getId().toString()));

        assertFalse(upcomingIds.contains(
                cancelledEvent.getId().toString()));

        assertTrue(upcomingIds.contains(
                futureEvent.getId().toString()));
    }

    // ============================================================
    // 14. Reject nonexistent events
    // ============================================================

    @Test
    void shouldReturnNotFoundForNonexistentEvent() {

        UUID missingId = UUID.randomUUID();

        GraphQlTester.Response response = graphQlTester
                .document(GET_EVENT)
                .variable("eventId", missingId.toString())
                .execute();

        response.errors().satisfy(errors -> {

            assertEquals(1, errors.size());

            ResponseError error = errors.get(0);

            assertEquals(
                    "NOT_FOUND",
                    String.valueOf(error.getErrorType()));

            assertTrue(
                    error.getMessage().contains(missingId.toString()));

            assertEquals("getEvent", error.getPath());
        });

        response.path("getEvent").valueIsNull();
    }

    // ============================================================
    // 15. Regression test for invalid UUID handling
    // ============================================================

    @Test
    void shouldReturnBadRequestForInvalidEventUuid() {

        GraphQlTester.Response response = graphQlTester
                .document(GET_EVENT)
                .variable("eventId", "abc")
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

            assertEquals("getEvent", error.getPath());

            assertFalse(
                    error.getMessage().contains("INTERNAL_ERROR"));

            assertFalse(
                    error.getMessage().contains("org.springframework"));

            assertFalse(
                    error.getMessage().contains("java.lang"));
        });

        response.path("getEvent").valueIsNull();
    }

    // ============================================================
    // 16. Reject a missing mandatory event ID
    // ============================================================

    @Test
    void shouldRejectMissingEventId() {

        String document = """
                query {
                    getEvent {
                        id
                        title
                    }
                }
                """;

        assertGraphQlValidationError(document);
    }

    // ============================================================
    // 17. Reject explicit null for the upcoming argument
    // ============================================================

    @Test
    void shouldRejectNullUpcomingArgument() {

        String document = """
                query {
                    getEvents(upcoming: null) {
                        id
                    }
                }
                """;

        assertGraphQlValidationError(document);
    }

    // ============================================================
    // 18. Reject invalid Boolean arguments
    // ============================================================

    @Test
    void shouldRejectInvalidUpcomingArgument() {

        String document = """
                query {
                    getEvents(upcoming: "yes") {
                        id
                    }
                }
                """;

        assertGraphQlValidationError(document);
    }

    // ============================================================
    // 19. Reject unknown event attributes
    // ============================================================

    @Test
    void shouldRejectUnknownEventAttribute() {

        String document = """
                query {
                    getEvents {
                        nonexistentField
                    }
                }
                """;

        assertGraphQlValidationError(document);
    }

    // ============================================================
    // 20. Preserve successful fields in partial responses
    // ============================================================

    @Test
    void shouldPreserveValidDataWhenAnotherEventIsMissing() {

        String document = """
                query PartialEvents(
                    $missingId: ID!
                    $validId: ID!
                ) {
                    missingEvent: getEvent(eventId: $missingId) {
                        id
                        title
                    }

                    validEvent: getEvent(eventId: $validId) {
                        id
                        title
                        status
                    }

                    allEvents: getEvents {
                        id
                    }
                }
                """;

        GraphQlTester.Response response = graphQlTester
                .document(document)
                .variable("missingId", UUID.randomUUID().toString())
                .variable("validId", futureEvent.getId().toString())
                .execute();

        response.errors().satisfy(errors -> {

            assertEquals(1, errors.size());

            ResponseError error = errors.get(0);

            assertEquals(
                    "NOT_FOUND",
                    String.valueOf(error.getErrorType()));

            assertEquals("missingEvent", error.getPath());
        });

        response.path("missingEvent").valueIsNull();

        response.path("validEvent.id")
                .entity(String.class)
                .isEqualTo(futureEvent.getId().toString());

        response.path("validEvent.title")
                .entity(String.class)
                .isEqualTo("Future Event");

        response.path("validEvent.status")
                .entity(String.class)
                .isEqualTo("ACTIVE");

        List<String> allIds = response
                .path("allEvents[*].id")
                .entityList(String.class)
                .get();

        assertTrue(allIds.contains(
                futureEvent.getId().toString()));
    }

    // ============================================================
    // Helper methods
    // ============================================================

    private List<String> retrieveUpcomingEventIds() {

        GraphQlTester.Response response = graphQlTester
                .document(GET_UPCOMING_EVENTS)
                .execute();

        response.errors().verify();

        return response
                .path("getEvents[*].id")
                .entityList(String.class)
                .get();
    }

    private void assertGraphQlValidationError(String document) {

        GraphQlTester.Response response = graphQlTester
                .document(document)
                .execute();

        response.errors().satisfy(errors -> {

            assertFalse(
                    errors.isEmpty(),
                    "GraphQL must reject the invalid query");

            for (ResponseError error : errors) {

                assertEquals(
                        "ValidationError",
                        String.valueOf(error.getErrorType()));

                assertNotNull(error.getMessage());

                assertFalse(error.getMessage().isBlank());
            }
        });
    }
}