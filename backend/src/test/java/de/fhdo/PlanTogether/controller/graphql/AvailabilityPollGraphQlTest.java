package de.fhdo.PlanTogether.controller.graphql;

import de.fhdo.PlanTogether.bootstrap.DummyDataBootstrap;
import de.fhdo.PlanTogether.dto.availabilitypoll.AvailabilityPollDto;
import de.fhdo.PlanTogether.dto.availabilitypoll.PollDateDto;
import de.fhdo.PlanTogether.repositories.availabilitypoll.AvailabilityPollRepository;
import de.fhdo.PlanTogether.services.availabilitypoll.AvailabilityMarkService;
import de.fhdo.PlanTogether.services.availabilitypoll.AvailabilityPollService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.graphql.ResponseError;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.graphql.test.tester.HttpGraphQlTester;
import org.springframework.boot.graphql.test.autoconfigure.tester.AutoConfigureHttpGraphQlTester;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the GraphQL API of the availability poll against the data seeded by {@link DummyDataBootstrap}
 * (seeded poll: 3 days, 09:00-13:00, marks of Alice, Ben and Chris; Dana has no marks;
 * scratch event: an event without a poll).
 *
 * The database is an in-memory H2 that is created for the test run, so no real data is touched.
 * The context (and the seeded data) is shared by all tests, so every test that writes cleans up
 * after itself in {@link #cleanUp()}: Dana's marks are cleared and the scratch poll is deleted.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureHttpGraphQlTester
class AvailabilityPollGraphQlTest {

    // ============ documents ============

    private static final String POLL_BY_EVENT = """
            query($eventId: ID!) {
              getPoll(eventId: $eventId) {
                id startTime endTime timeZoneId
                pollDates { id day availabilityMarks { startTime endTime user { id } } }
              }
            }
            """;

    private static final String GROUP_MARKS = """
            query($pollId: ID!) {
              getGroupMarks(pollId: $pollId) { start end availableCount userIds users { id } }
            }
            """;

    private static final String SUGGESTIONS = """
            query($pollId: ID!, $max: Int!) {
              getSuggestions(pollId: $pollId, max: $max) { start end availableCount userIds users { id } }
            }
            """;

    private static final String USER_MARKS = """
            query($pollId: ID!, $userId: ID!) {
              getUserMarks(pollId: $pollId, userId: $userId) {
                id day
                availabilityMarks { startTime endTime user { id } }
              }
            }
            """;

    private static final String CREATE_POLL = """
            mutation($eventId: ID!, $input: CreatePollInput!) {
              createPoll(eventId: $eventId, input: $input) {
                id startTime endTime timeZoneId
                pollDates { id day }
              }
            }
            """;

    private static final String UPDATE_POLL = """
            mutation($pollId: ID!, $input: UpdatePollInput!) {
              updatePoll(pollId: $pollId, input: $input) {
                id startTime endTime
                pollDates { id day }
              }
            }
            """;

    private static final String DELETE_POLL = """
            mutation($pollId: ID!) {
              deletePoll(pollId: $pollId)
            }
            """;

    private static final String SET_MARKS = """
            mutation($pollId: ID!, $userId: ID!, $days: [PollDateMarksInput!]!) {
              updateUserMarks(pollId: $pollId, userId: $userId, markedDays: $days) {
                id day
                availabilityMarks { startTime endTime }
              }
            }
            """;

    // ============ setup ============

    @Autowired
    private HttpGraphQlTester graphQlTester;
    @Autowired
    private DummyDataBootstrap bootstrap;
    @Autowired
    private AvailabilityPollService pollService;
    @Autowired
    private AvailabilityMarkService markService;
    @Autowired
    private AvailabilityPollRepository pollRepository;

    private UUID pollId;
    private UUID eventId;
    private UUID scratchEventId;
    private UUID aliceId;
    private UUID danaId;

    @BeforeEach
    void setUp() {
        pollId = bootstrap.getPollId();
        eventId = bootstrap.getEventId();
        scratchEventId = bootstrap.getScratchEventId();
        aliceId = bootstrap.getAliceId();
        danaId = bootstrap.getDanaId();
    }

    @AfterEach
    void cleanUp() {
        markService.setAvailability(pollId, danaId, List.of());
        pollRepository.findByEventId(scratchEventId)
                .ifPresent(poll -> pollService.deletePoll(null, poll.getId()));
    }

    // ============ queries ============

    @Test
    void getPoll_returnsSeededPoll() {
        graphQlTester.document(POLL_BY_EVENT)
                .variable("eventId", eventId.toString())
                .execute()
                .path("getPoll.id").entity(String.class).isEqualTo(pollId.toString())
                .path("getPoll.startTime").entity(String.class).isEqualTo("09:00")
                .path("getPoll.endTime").entity(String.class).isEqualTo("13:00")
                .path("getPoll.timeZoneId").entity(String.class).isEqualTo("Europe/Berlin")
                .path("getPoll.pollDates").entityList(Object.class).hasSize(3)
                .path("getPoll.pollDates[0].availabilityMarks").entityList(Object.class).hasSize(3)
                .path("getPoll.pollDates[1].availabilityMarks").entityList(Object.class).hasSize(3)
                .path("getPoll.pollDates[2].availabilityMarks").entityList(Object.class).hasSize(2);
    }

    @Test
    void getPoll_includesEvent() {
        graphQlTester.document("""
                        query($eventId: ID!) {
                          getPoll(eventId: $eventId) { id eventId event { id groupId title } }
                        }
                        """)
                .variable("eventId", eventId.toString())
                .execute()
                .path("getPoll.eventId").entity(String.class).isEqualTo(eventId.toString())
                .path("getPoll.event.id").entity(String.class).isEqualTo(eventId.toString())
                .path("getPoll.event.title").entity(String.class).isEqualTo("Planning Meeting")
                .path("getPoll.event.groupId").hasValue();
    }

    @Test
    void getPoll_eventWithoutPoll_isNotFound() {
        assertError(graphQlTester.document(POLL_BY_EVENT)
                        .variable("eventId", scratchEventId.toString())
                        .execute(),
                "NOT_FOUND", "AvailabilityPoll of event not found");
    }

    @Test
    void nestedFields_workLikeTheRootQueries() {
        graphQlTester.document("""
                        query($eventId: ID!) {
                          getPoll(eventId: $eventId) {
                            suggestions(max: 1) { availableCount }
                            groupMarks { availableCount }
                          }
                        }
                        """)
                .variable("eventId", eventId.toString())
                .execute()
                .path("getPoll.suggestions").entityList(Object.class).hasSize(1)
                .path("getPoll.groupMarks").entityList(Object.class).hasSize(13);
    }

    @Test
    void marks_canNavigateBackToPollDateAndPoll() {
        graphQlTester.document("""
                        query($eventId: ID!) {
                          getPoll(eventId: $eventId) {
                            pollDates { poll { id } availabilityMarks { pollDate { id } } }
                          }
                        }
                        """)
                .variable("eventId", eventId.toString())
                .execute()
                .path("getPoll.pollDates[0].poll.id").entity(String.class).isEqualTo(pollId.toString())
                .path("getPoll.pollDates[0].availabilityMarks[0].pollDate.id").entity(String.class)
                .isEqualTo(pollDateId(pollId, 0).toString());
    }

    @Test
    void getGroupMarks_listsEverySlotWithAtLeastOneUser() {
        graphQlTester.document(GROUP_MARKS)
                .variable("pollId", pollId.toString())
                .execute()
                .path("getGroupMarks[*].availableCount").entityList(Integer.class).satisfies(counts -> {
                    assertEquals(13, counts.size());
                    assertEquals(2, counts.stream().filter(count -> count == 3).count());
                })
                // first slot: only Alice is available
                .path("getGroupMarks[0].users").entityList(Object.class).hasSize(1);
    }

    @Test
    void getSuggestions_defaultReturnsTheThreeBestPeriods() {
        graphQlTester.document("""
                        query($pollId: ID!) {
                          getSuggestions(pollId: $pollId) { availableCount userIds users { id } }
                        }
                        """)
                .variable("pollId", pollId.toString())
                .execute()
                .path("getSuggestions[*].availableCount").entityList(Integer.class)
                .satisfies(counts -> assertEquals(List.of(3, 3, 2), counts))
                .path("getSuggestions[0].userIds").entityList(String.class).hasSize(3)
                .path("getSuggestions[0].users").entityList(Object.class).hasSize(3);
    }

    @Test
    void getSuggestions_respectsMax() {
        graphQlTester.document(SUGGESTIONS)
                .variable("pollId", pollId.toString())
                .variable("max", 2)
                .execute()
                .path("getSuggestions").entityList(Object.class).hasSize(2);
    }

    @Test
    void getSuggestions_maxBelowOne_isBadRequest() {
        assertError(graphQlTester.document(SUGGESTIONS)
                        .variable("pollId", pollId.toString())
                        .variable("max", 0)
                        .execute(),
                "BAD_REQUEST", "at least 1");
    }

    @Test
    void getUserMarks_returnsOnlyTheMarksOfThatUser() {
        queryUserMarks(pollId, aliceId)
                .path("getUserMarks").entityList(Object.class).hasSize(3)
                .path("getUserMarks[0].availabilityMarks").entityList(Object.class).hasSize(1)
                .path("getUserMarks[0].availabilityMarks[0].startTime").entity(String.class).isEqualTo("10:00")
                .path("getUserMarks[0].availabilityMarks[0].endTime").entity(String.class).isEqualTo("12:00")
                .path("getUserMarks[0].availabilityMarks[0].user.id").entity(String.class).isEqualTo(aliceId.toString())
                .path("getUserMarks[2].availabilityMarks[0].startTime").entity(String.class).isEqualTo("12:00");
    }

    @Test
    void getUserMarks_unknownUserOrPoll_isNotFound() {
        assertError(queryUserMarks(pollId, UUID.randomUUID()), "NOT_FOUND", "User not found");
        assertError(queryUserMarks(UUID.randomUUID(), aliceId), "NOT_FOUND", "AvailabilityPoll not found");
    }

    // ============ mutations: user marks ============

    @Test
    void updateUserMarks_mergesOverlappingRangesAndLeavesOthersUntouched() {
        UUID day1 = pollDateId(pollId, 0);

        setMarks(pollId, danaId, List.of(
                markedDay(day1, List.of(mark("10:00", "11:00"), mark("10:30", "12:00")))))
                .path("updateUserMarks").entityList(Object.class).hasSize(3)
                .path("updateUserMarks[0].availabilityMarks").entityList(Object.class).hasSize(1)
                .path("updateUserMarks[0].availabilityMarks[0].startTime").entity(String.class).isEqualTo("10:00")
                .path("updateUserMarks[0].availabilityMarks[0].endTime").entity(String.class).isEqualTo("12:00")
                .path("updateUserMarks[1].availabilityMarks").entityList(Object.class).hasSize(0);

        // the change is stored ...
        queryUserMarks(pollId, danaId)
                .path("getUserMarks[0].availabilityMarks").entityList(Object.class).hasSize(1);
        // ... and Alice's marks are not affected
        queryUserMarks(pollId, aliceId)
                .path("getUserMarks[0].availabilityMarks[0].startTime").entity(String.class).isEqualTo("10:00");
    }

    @Test
    void updateUserMarks_emptyListClearsAllMarksOfTheUser() {
        UUID day1 = pollDateId(pollId, 0);
        setMarks(pollId, danaId, List.of(markedDay(day1, List.of(mark("09:00", "10:00")))))
                .path("updateUserMarks[0].availabilityMarks").entityList(Object.class).hasSize(1);

        setMarks(pollId, danaId, List.of())
                .path("updateUserMarks[0].availabilityMarks").entityList(Object.class).hasSize(0);
        queryUserMarks(pollId, danaId)
                .path("getUserMarks[0].availabilityMarks").entityList(Object.class).hasSize(0);
    }

    @Test
    void updateUserMarks_invalidMarks_areBadRequest() {
        UUID day1 = pollDateId(pollId, 0);

        assertError(setMarks(pollId, danaId, List.of(markedDay(day1, List.of(mark("08:00", "08:30"))))),
                "BAD_REQUEST", "outside of the poll");
        assertError(setMarks(pollId, danaId, List.of(markedDay(day1, List.of(mark("10:15", "10:45"))))),
                "BAD_REQUEST", "30-minute grid");
        assertError(setMarks(pollId, danaId, List.of(markedDay(day1, List.of(mark("11:00", "10:00"))))),
                "BAD_REQUEST", "start time before its end time");
        assertError(setMarks(pollId, danaId, List.of(
                        markedDay(day1, List.of(mark("10:00", "10:30"))),
                        markedDay(day1, List.of(mark("11:00", "11:30"))))),
                "BAD_REQUEST", "given twice");
    }

    @Test
    void updateUserMarks_invalidDayBlocksTheWholeCall() {
        assertError(setMarks(pollId, danaId, List.of(
                        markedDay(pollDateId(pollId, 0), List.of(mark("10:00", "10:30"))),
                        markedDay(pollDateId(pollId, 1), List.of(mark("08:00", "08:30"))))),
                "BAD_REQUEST", "outside of the poll");

        // nothing was saved, not even the valid day
        queryUserMarks(pollId, danaId)
                .path("getUserMarks[0].availabilityMarks").entityList(Object.class).hasSize(0);
    }

    @Test
    void updateUserMarks_unknownIds_areNotFound() {
        UUID day1 = pollDateId(pollId, 0);

        assertError(setMarks(pollId, danaId, List.of(markedDay(UUID.randomUUID(), List.of()))),
                "NOT_FOUND", "PollDate not found");
        assertError(setMarks(pollId, UUID.randomUUID(), List.of(markedDay(day1, List.of()))),
                "NOT_FOUND", "User not found");
        assertError(setMarks(UUID.randomUUID(), danaId, List.of(markedDay(day1, List.of()))),
                "NOT_FOUND", "AvailabilityPoll not found");
    }

    @Test
    void updateUserMarks_missingDayId_isRejectedBySchema() {
        // the "id" of a day is mandatory in the schema, so the service is never called
        assertRejected(setMarks(pollId, danaId, List.of(Map.of("availabilityMarks", List.of()))));
    }

    // ============ mutations: poll ============

    @Test
    void createPoll_createsPollOnEventWithoutPoll() {
        createPoll(scratchEventId, pollInput("09:00", "12:00", "Europe/Berlin",
                List.of("2030-05-10", "2030-05-11")))
                .path("createPoll.id").entity(String.class).satisfies(id -> assertFalse(id.isBlank()))
                .path("createPoll.startTime").entity(String.class).isEqualTo("09:00")
                .path("createPoll.endTime").entity(String.class).isEqualTo("12:00")
                .path("createPoll.timeZoneId").entity(String.class).isEqualTo("Europe/Berlin")
                .path("createPoll.pollDates[*].day").entityList(String.class)
                .satisfies(days -> assertEquals(Set.of("2030-05-10", "2030-05-11"), new HashSet<>(days)));

        // the poll can now be found by its event
        graphQlTester.document(POLL_BY_EVENT)
                .variable("eventId", scratchEventId.toString())
                .execute()
                .path("getPoll.pollDates[0].day").entity(String.class).isEqualTo("2030-05-10")
                .path("getPoll.pollDates[1].day").entity(String.class).isEqualTo("2030-05-11");
    }

    @Test
    void createPoll_eventAlreadyHasPoll_isConflict() {
        assertError(createPoll(eventId, pollInput("09:00", "13:00", "Europe/Berlin", List.of("2030-05-10"))),
                "CONFLICT", "already has a poll");
    }

    @Test
    void createPoll_unknownEvent_isNotFound() {
        assertError(createPoll(UUID.randomUUID(),
                        pollInput("09:00", "13:00", "Europe/Berlin", List.of("2030-05-10"))),
                "NOT_FOUND", "Event not found");
    }

    @Test
    void createPoll_invalidInput_isBadRequest() {
        List<String> day = List.of("2030-05-10");

        assertError(createPoll(scratchEventId, pollInput("13:00", "09:00", "Europe/Berlin", day)),
                "BAD_REQUEST", "Start time must be before end time");
        assertError(createPoll(scratchEventId, pollInput("10:00", "10:00", "Europe/Berlin", day)),
                "BAD_REQUEST", "Start time must be before end time");
        assertError(createPoll(scratchEventId, pollInput("09:15", "13:00", "Europe/Berlin", day)),
                "BAD_REQUEST", "30-minute grid");
        assertError(createPoll(scratchEventId, pollInput("09:00", "13:00", "Mars/Olympus", day)),
                "BAD_REQUEST", "Invalid time zone");
        assertError(createPoll(scratchEventId, pollInput("09:00", "13:00", "Europe/Berlin", List.of())),
                "BAD_REQUEST", "at least one day");
    }

    @Test
    void createPoll_inputBrokenAtSchemaLevel_isRejected() {
        Map<String, Object> withoutTimeZone = Map.of(
                "startTime", "09:00",
                "endTime", "13:00",
                "pollDates", List.of(Map.of("day", "2030-05-10")));

        assertRejected(createPoll(scratchEventId, withoutTimeZone));
        // the scalars only accept ISO-8601 values
        assertRejected(createPoll(scratchEventId, pollInput("9am", "13:00", "Europe/Berlin", List.of("2030-05-10"))));
        assertRejected(createPoll(scratchEventId, pollInput("09:00", "13:00", "Europe/Berlin", List.of("10.05.2030"))));
    }

    @Test
    void updatePoll_shrinksWindowTrimsMarksAndReplacesDays() {
        UUID scratchPollId = createScratchPoll();   // 09:00-13:00, days 2030-05-10 and 2030-05-11
        UUID firstDay = pollDateId(scratchPollId, 0);
        setMarks(scratchPollId, aliceId, List.of(markedDay(firstDay, List.of(mark("09:00", "13:00")))))
                .path("updateUserMarks[0].availabilityMarks").entityList(Object.class).hasSize(1);

        updatePoll(scratchPollId, updateInput("10:00", "12:00", List.of("2030-05-10", "2030-05-12")))
                .path("updatePoll.startTime").entity(String.class).isEqualTo("10:00")
                .path("updatePoll.endTime").entity(String.class).isEqualTo("12:00")
                .path("updatePoll.pollDates[*].day").entityList(String.class)
                .satisfies(days -> assertEquals(Set.of("2030-05-10", "2030-05-12"), new HashSet<>(days)));

        // the mark of the kept day is trimmed to the new window, the new day has no marks
        queryUserMarks(scratchPollId, aliceId)
                .path("getUserMarks[0].availabilityMarks[0].startTime").entity(String.class).isEqualTo("10:00")
                .path("getUserMarks[0].availabilityMarks[0].endTime").entity(String.class).isEqualTo("12:00")
                .path("getUserMarks[1].availabilityMarks").entityList(Object.class).hasSize(0);
        // the kept day keeps its id
        assertEquals(firstDay, pollDateId(scratchPollId, 0));
    }

    @Test
    void updatePoll_invalidInput_isRejected() {
        UUID scratchPollId = createScratchPoll();
        List<String> day = List.of("2030-05-10");

        assertError(updatePoll(scratchPollId, updateInput("12:00", "10:00", day)),
                "BAD_REQUEST", "Start time must be before end time");
        assertError(updatePoll(scratchPollId, updateInput("09:15", "12:00", day)),
                "BAD_REQUEST", "30-minute grid");
        assertError(updatePoll(scratchPollId, updateInput("10:00", "12:00", List.of())),
                "BAD_REQUEST", "at least one day");
        assertError(updatePoll(UUID.randomUUID(), updateInput("10:00", "12:00", day)),
                "NOT_FOUND", "AvailabilityPoll not found");
    }

    @Test
    void deletePoll_removesPollAndSecondDeleteIsNotFound() {
        UUID scratchPollId = createScratchPoll();

        deletePoll(scratchPollId).path("deletePoll").entity(Boolean.class).isEqualTo(true);

        assertError(graphQlTester.document(POLL_BY_EVENT)
                        .variable("eventId", scratchEventId.toString())
                        .execute(),
                "NOT_FOUND", "AvailabilityPoll of event not found");
        assertError(deletePoll(scratchPollId), "NOT_FOUND", "AvailabilityPoll not found");
    }

    // ============ helpers: requests ============

    private GraphQlTester.Response queryUserMarks(UUID poll, UUID user) {
        return graphQlTester.document(USER_MARKS)
                .variable("pollId", poll.toString())
                .variable("userId", user.toString())
                .execute();
    }

    private GraphQlTester.Response setMarks(UUID poll, UUID user, List<Map<String, Object>> days) {
        return graphQlTester.document(SET_MARKS)
                .variable("pollId", poll.toString())
                .variable("userId", user.toString())
                .variable("days", days)
                .execute();
    }

    private GraphQlTester.Response createPoll(UUID event, Map<String, Object> input) {
        return graphQlTester.document(CREATE_POLL)
                .variable("eventId", event.toString())
                .variable("input", input)
                .execute();
    }

    private GraphQlTester.Response updatePoll(UUID poll, Map<String, Object> input) {
        return graphQlTester.document(UPDATE_POLL)
                .variable("pollId", poll.toString())
                .variable("input", input)
                .execute();
    }

    private GraphQlTester.Response deletePoll(UUID poll) {
        return graphQlTester.document(DELETE_POLL)
                .variable("pollId", poll.toString())
                .execute();
    }

    /** The id of the n-th day (sorted by date) of the given poll. */
    private UUID pollDateId(UUID poll, int index) {
        String id = queryUserMarks(poll, aliceId)
                .path("getUserMarks[" + index + "].id").entity(String.class).get();
        return UUID.fromString(id);
    }

    /** Creates a poll (09:00-13:00, 2030-05-10 and 2030-05-11) on the scratch event, bypassing GraphQL. */
    private UUID createScratchPoll() {
        List<PollDateDto> days = List.of(
                new PollDateDto(LocalDate.of(2030, 5, 10), null),
                new PollDateDto(LocalDate.of(2030, 5, 11), null));
        AvailabilityPollDto dto = new AvailabilityPollDto(
                LocalTime.of(9, 0), LocalTime.of(13, 0), "Europe/Berlin", scratchEventId, days);
        return pollService.createPoll(null, dto).getId();
    }

    // ============ helpers: input values ============

    private static Map<String, Object> pollInput(String start, String end, String timeZone, List<String> days) {
        return Map.of(
                "startTime", start,
                "endTime", end,
                "timeZoneId", timeZone,
                "pollDates", days.stream().map(day -> Map.of("day", day)).toList());
    }

    private static Map<String, Object> updateInput(String start, String end, List<String> days) {
        return Map.of(
                "startTime", start,
                "endTime", end,
                "pollDates", days.stream().map(day -> Map.of("day", day)).toList());
    }

    private static Map<String, Object> mark(String start, String end) {
        return Map.of("startTime", start, "endTime", end);
    }

    private static Map<String, Object> markedDay(UUID dayId, List<Map<String, Object>> marks) {
        return Map.of("id", dayId.toString(), "availabilityMarks", marks);
    }

    // ============ helpers: assertions ============

    /** Expects exactly one error with the given classification and a message containing the given text. */
    private static void assertError(GraphQlTester.Response response, String classification, String messagePart) {
        response.errors().satisfy(errors -> {
            assertEquals(1, errors.size(), "expected exactly one error, got: " + errors);
            ResponseError error = errors.get(0);
            assertEquals(classification, String.valueOf(error.getErrorType()), "error: " + error.getMessage());
            assertTrue(error.getMessage().contains(messagePart),
                    "expected message containing '" + messagePart + "' but was: " + error.getMessage());
        });
    }

    /** Expects an error without caring about its text (used for what the schema rejects before the service runs). */
    private static void assertRejected(GraphQlTester.Response response) {
        response.errors().satisfy(errors -> assertFalse(errors.isEmpty(), "expected the request to be rejected"));
    }
}