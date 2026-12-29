package de.fhdo.PlanTogether.demo;

import de.fhdo.PlanTogether.bootstrap.DummyDataBootstrap;
import de.fhdo.PlanTogether.dto.availabilitypoll.AvailabilityMarkDto;
import de.fhdo.PlanTogether.dto.availabilitypoll.AvailabilityPollDto;
import de.fhdo.PlanTogether.dto.availabilitypoll.DateSuggestionDto;
import de.fhdo.PlanTogether.dto.availabilitypoll.OverlapSlotDto;
import de.fhdo.PlanTogether.dto.availabilitypoll.PollDateDto;
import de.fhdo.PlanTogether.exceptions.ResourceNotFoundException;
import de.fhdo.PlanTogether.services.availabilitypoll.AvailabilityAnalysisService;
import de.fhdo.PlanTogether.services.availabilitypoll.AvailabilityMarkService;
import de.fhdo.PlanTogether.services.availabilitypoll.AvailabilityPollService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Calls every method of the availability services once and prints the results to the console.
 * Works on the data seeded by {@link DummyDataBootstrap}. The seeded poll is left unchanged at
 * the end: everything is either reverted or done on a scratch poll (on its own event) that gets deleted.
 *
 * Only active with demo.availability=true in application.properties.
 * Lines starting with "OK:" are expected failures, "ERROR:" marks an unexpected result.
 */
@Component
@ConditionalOnProperty(name = "demo.availability", havingValue = "true")
public class AvailabilityDemoRunner implements CommandLineRunner {
    private final AvailabilityPollService pollService;
    private final AvailabilityMarkService markService;
    private final AvailabilityAnalysisService analysisService;
    private final DummyDataBootstrap bootstrap;

    private final Map<UUID, String> names = new HashMap<>();

    public AvailabilityDemoRunner(AvailabilityPollService pollService,
                                  AvailabilityMarkService markService,
                                  AvailabilityAnalysisService analysisService,
                                  DummyDataBootstrap bootstrap) {
        this.pollService = pollService;
        this.markService = markService;
        this.analysisService = analysisService;
        this.bootstrap = bootstrap;
    }

    @Override
    public void run(String... args) {
        UUID eventId = bootstrap.getEventId();
        UUID scratchEventId = bootstrap.getScratchEventId();
        UUID alice = bootstrap.getAliceId();
        UUID ben = bootstrap.getBenId();
        UUID chris = bootstrap.getChrisId();
        UUID dana = bootstrap.getDanaId();
        names.put(alice, "Alice");
        names.put(ben, "Ben");
        names.put(chris, "Chris");
        names.put(dana, "Dana");

        // ---------- 1. Read the seeded poll ----------
        section("1) Seeded poll (getPollByEventId, getPollById)");
        AvailabilityPollDto seeded = pollService.getPollByEventId(eventId);
        printPoll(seeded);
        final UUID pollId = seeded.getId();
        final UUID day1 = seeded.getPollDates().get(0).getId();
        final UUID day2 = seeded.getPollDates().get(1).getId();
        System.out.println("   Same poll by id: " + pollService.getPollById(pollId).getId().equals(pollId)
                + " (expected true)");
        expect("Unknown event has no poll", ResourceNotFoundException.class,
                () -> pollService.getPollByEventId(UUID.randomUUID()));
        expect("Unknown poll id", ResourceNotFoundException.class,
                () -> pollService.getPollById(UUID.randomUUID()));
        expect("Second poll for the same event", IllegalStateException.class,
                () -> pollService.createPoll(alice, pollDto(time(9, 0), time(13, 0), "Europe/Berlin",
                        eventId, List.of(LocalDate.now().plusDays(10)))));

        // ---------- 2. Overlaps ----------
        section("2) Overlaps (getOverlapSlots, only slots with at least one user)");
        for (OverlapSlotDto slot : analysisService.getOverlapSlots(pollId)) {
            System.out.println("   " + slot.getStart().toLocalDate() + " "
                    + slot.getStart().toLocalTime() + "-" + slot.getEnd().toLocalTime()
                    + "  " + slot.getAvailableCount() + " user(s): " + nameList(slot.getUserIds()));
        }

        // ---------- 3. Suggestions ----------
        section("3) Suggestions (suggest, top 5)");
        printSuggestions("Periods with the same group continuously available",
                analysisService.suggest(pollId, 5));
        expect("max smaller than 1", IllegalArgumentException.class,
                () -> analysisService.suggest(pollId, 0));

        // ---------- 4. Availability (Dana on day 1 and day 2) ----------
        section("4) Availability (setAvailability, getMarksByUser)");

        printUserMarks("Dana: 09:00-11:00 on day 1",
                markService.setAvailability(pollId, dana, List.of(day(day1, range(9, 0, 11, 0)))));
        printUserMarks("Dana: same again (unchanged, nothing written)",
                markService.setAvailability(pollId, dana, List.of(day(day1, range(9, 0, 11, 0)))));
        printUserMarks("Dana: 09:00-09:30 and 10:00-11:00 (gap at 09:30, two marks)",
                markService.setAvailability(pollId, dana,
                        List.of(day(day1, range(9, 0, 9, 30), range(10, 0, 11, 0)))));
        printUserMarks("Dana: touching ranges 09:00-09:30, 09:30-10:00, 10:00-11:00 (merge to one mark)",
                markService.setAvailability(pollId, dana,
                        List.of(day(day1, range(9, 0, 9, 30), range(9, 30, 10, 0), range(10, 0, 11, 0)))));
        printUserMarks("Dana: overlapping ranges 09:00-10:00 and 09:30-11:00 (merge to one mark)",
                markService.setAvailability(pollId, dana,
                        List.of(day(day1, range(9, 0, 10, 0), range(9, 30, 11, 0)))));
        printUserMarks("Dana: only 09:00-10:00 (partial delete)",
                markService.setAvailability(pollId, dana, List.of(day(day1, range(9, 0, 10, 0)))));
        printUserMarks("Dana: day 1 and day 2 in one call",
                markService.setAvailability(pollId, dana, List.of(
                        day(day1, range(9, 0, 10, 0)),
                        day(day2, range(11, 0, 12, 0)))));
        printUserMarks("Dana: only day 1 given (day 2 is cleared as well)",
                markService.setAvailability(pollId, dana, List.of(day(day1, range(9, 0, 10, 0)))));
        printUserMarks("Dana: empty list (everything cleared)",
                markService.setAvailability(pollId, dana, List.of()));
        printUserMarks("Dana: marks afterwards (getMarksByUser)", markService.getMarksByUser(pollId, dana));
        System.out.println("   Alice's marks are untouched: "
                + countMarks(markService.getMarksByUser(pollId, alice)) + " (expected 3)");

        expect("Mark outside the poll time window", IllegalArgumentException.class,
                () -> markService.setAvailability(pollId, dana, List.of(day(day1, range(8, 0, 8, 30)))));
        expect("Mark not on the 30-minute grid", IllegalArgumentException.class,
                () -> markService.setAvailability(pollId, dana, List.of(day(day1, range(10, 15, 10, 45)))));
        expect("Mark with start after end", IllegalArgumentException.class,
                () -> markService.setAvailability(pollId, dana, List.of(day(day1, range(11, 0, 10, 0)))));
        expect("Day given twice", IllegalArgumentException.class,
                () -> markService.setAvailability(pollId, dana, List.of(
                        day(day1, range(10, 0, 10, 30)),
                        day(day1, range(11, 0, 11, 30)))));
        expect("No days given (null)", IllegalArgumentException.class,
                () -> markService.setAvailability(pollId, dana, null));
        expect("Unknown poll date", ResourceNotFoundException.class,
                () -> markService.setAvailability(pollId, dana,
                        List.of(day(UUID.randomUUID(), range(10, 0, 10, 30)))));
        expect("Unknown user", ResourceNotFoundException.class,
                () -> markService.setAvailability(pollId, UUID.randomUUID(),
                        List.of(day(day1, range(10, 0, 10, 30)))));
        expect("Unknown poll", ResourceNotFoundException.class,
                () -> markService.setAvailability(UUID.randomUUID(), dana,
                        List.of(day(day1, range(10, 0, 10, 30)))));
        expect("Invalid day blocks the whole call", IllegalArgumentException.class,
                () -> markService.setAvailability(pollId, dana, List.of(
                        day(day1, range(10, 0, 10, 30)),
                        day(day2, range(8, 0, 8, 30)))));
        System.out.println("   Dana's marks after the failed calls: "
                + countMarks(markService.getMarksByUser(pollId, dana)) + " (expected 0, nothing was saved)");

        // ---------- 5. Update the seeded poll: add and remove a day ----------
        section("5) Update poll (updatePoll: add a day, then remove it again)");
        List<LocalDate> originalDays = seeded.getPollDates().stream().map(PollDateDto::getDay).toList();
        LocalDate extraDay = originalDays.get(originalDays.size() - 1).plusDays(1);
        List<LocalDate> withExtraDay = new ArrayList<>(originalDays);
        withExtraDay.add(extraDay);

        AvailabilityPollDto withExtra = update(alice, pollId,
                pollDto(seeded.getStartTime(), seeded.getEndTime(), seeded.getTimeZoneId(), eventId, withExtraDay));
        System.out.println("   After adding a day: " + withExtra.getPollDates().size() + " days (expected 4)");
        System.out.println("   Marks on day 1 are kept: "
                + withExtra.getPollDates().get(0).getAvailabilityMarks().size() + " (expected 3)");
        System.out.println("   Marks on the new day: "
                + withExtra.getPollDates().get(3).getAvailabilityMarks().size() + " (expected 0)");

        AvailabilityPollDto afterRemove = update(alice, pollId,
                pollDto(seeded.getStartTime(), seeded.getEndTime(), seeded.getTimeZoneId(), eventId, originalDays));
        System.out.println("   After removing it again: " + afterRemove.getPollDates().size() + " days (expected 3)");
        System.out.println("   Day 1 kept its id: "
                + afterRemove.getPollDates().get(0).getId().equals(day1) + " (expected true)");
        expect("Updating an unknown poll", ResourceNotFoundException.class,
                () -> update(alice, UUID.randomUUID(),
                        pollDto(time(9, 0), time(13, 0), "Europe/Berlin", eventId, originalDays)));

        // ---------- 6. Scratch poll: create, validate, update, delete ----------
        section("6) Scratch poll on its own event (createPoll, updatePoll, deletePoll)");
        LocalDate scratchDay = LocalDate.now().plusDays(10);
        List<LocalDate> scratchDays = List.of(scratchDay);

        expect("Creating a poll without dates", IllegalArgumentException.class,
                () -> pollService.createPoll(alice,
                        pollDto(time(9, 0), time(13, 0), "Europe/Berlin", scratchEventId, List.of())));
        expect("Creating a poll with start after end", IllegalArgumentException.class,
                () -> pollService.createPoll(alice,
                        pollDto(time(13, 0), time(9, 0), "Europe/Berlin", scratchEventId, scratchDays)));
        expect("Creating a poll with an invalid time zone", IllegalArgumentException.class,
                () -> pollService.createPoll(alice,
                        pollDto(time(9, 0), time(13, 0), "Mars/Olympus", scratchEventId, scratchDays)));
        expect("Creating a poll for an unknown event", ResourceNotFoundException.class,
                () -> pollService.createPoll(alice,
                        pollDto(time(9, 0), time(13, 0), "Europe/Berlin", UUID.randomUUID(), scratchDays)));

        AvailabilityPollDto scratch = pollService.createPoll(alice,
                pollDto(time(9, 0), time(13, 0), "Europe/Berlin", scratchEventId, scratchDays));
        final UUID scratchId = scratch.getId();
        final UUID scratchDayId = scratch.getPollDates().get(0).getId();
        System.out.println("   Created scratch poll with " + scratch.getPollDates().size() + " day");

        markService.setAvailability(scratchId, alice, List.of(day(scratchDayId, range(9, 0, 13, 0))));
        markService.setAvailability(scratchId, ben, List.of(day(scratchDayId, range(12, 0, 13, 0))));
        markService.setAvailability(scratchId, chris, List.of(day(scratchDayId, range(10, 0, 11, 0))));
        System.out.println("   Marks before the window change:");
        printPoll(pollService.getPollById(scratchId));

        LocalDate secondScratchDay = scratchDay.plusDays(1);
        AvailabilityPollDto narrowed = update(alice, scratchId,
                pollDto(time(10, 30), time(12, 0), "Europe/Berlin", scratchEventId,
                        List.of(scratchDay, secondScratchDay)));
        System.out.println("   After changing the window to 10:30-12:00 and adding a second day"
                + " (marks clipped, Ben removed):");
        printPoll(narrowed);

        expect("Poll date that belongs to another poll", ResourceNotFoundException.class,
                () -> markService.setAvailability(pollId, alice,
                        List.of(day(scratchDayId, range(10, 0, 10, 30)))));
        expect("Update with start after end", IllegalArgumentException.class,
                () -> update(alice, scratchId,
                        pollDto(time(12, 0), time(10, 30), "Europe/Berlin", scratchEventId, scratchDays)));
        expect("Update with a time window not on the grid", IllegalArgumentException.class,
                () -> update(alice, scratchId,
                        pollDto(time(9, 15), time(12, 0), "Europe/Berlin", scratchEventId, scratchDays)));
        expect("Update without any day", IllegalArgumentException.class,
                () -> update(alice, scratchId,
                        pollDto(time(10, 30), time(12, 0), "Europe/Berlin", scratchEventId, List.of())));

        AvailabilityPollDto withoutFirstDay = update(alice, scratchId,
                pollDto(time(10, 30), time(12, 0), "Europe/Berlin", scratchEventId, List.of(secondScratchDay)));
        System.out.println("   After removing the first day (with its marks): "
                + withoutFirstDay.getPollDates().size() + " day (expected 1)");

        pollService.deletePoll(alice, scratchId);
        expect("Loading the deleted poll by id", ResourceNotFoundException.class,
                () -> pollService.getPollById(scratchId));
        expect("Loading the deleted poll by event", ResourceNotFoundException.class,
                () -> pollService.getPollByEventId(scratchEventId));
        expect("Deleting it a second time", ResourceNotFoundException.class,
                () -> pollService.deletePoll(alice, scratchId));

        // ---------- 7. Seeded poll must be unchanged ----------
        section("7) Seeded poll after all tests (must be unchanged)");
        printPoll(pollService.getPollById(pollId));

        System.out.println();
        System.out.println("=== Demo finished ===");
        System.out.println();
        System.out.println("   eventId:        " + eventId);
        System.out.println("   scratchEventId: " + scratchEventId);
        System.out.println();
        System.out.println("=== Server-Rendered View URLs ===");
        System.out.println("   As Alice: http://localhost:8080/availability/" + pollId + "?userId=" + alice);
        System.out.println("   As Ben:   http://localhost:8080/availability/" + pollId + "?userId=" + ben);
        System.out.println("   As Chris: http://localhost:8080/availability/" + pollId + "?userId=" + chris);
        System.out.println("   As Dana:  http://localhost:8080/availability/" + pollId + "?userId=" + dana);
    }

    // ---------- helpers (unchanged) ----------

    private static LocalTime time(int hour, int minute) {
        return LocalTime.of(hour, minute);
    }

    private static AvailabilityPollDto pollDto(LocalTime from, LocalTime to, String zone,
                                               UUID eventId, List<LocalDate> days) {
        List<PollDateDto> dates = days.stream().map(d -> new PollDateDto(d, null)).toList();
        return new AvailabilityPollDto(from, to, zone, eventId, dates);
    }

    private AvailabilityPollDto update(UUID actingUserId, UUID pollId, AvailabilityPollDto dto) {
        dto.setId(pollId);
        return pollService.updatePoll(actingUserId, dto);
    }

    private static AvailabilityMarkDto range(int fromHour, int fromMinute, int toHour, int toMinute) {
        AvailabilityMarkDto mark = new AvailabilityMarkDto();
        mark.setStartTime(time(fromHour, fromMinute));
        mark.setEndTime(time(toHour, toMinute));
        return mark;
    }

    /** A day with the given marks, a day without marks clears the user's marks of that day */
    private static PollDateDto day(UUID dayId, AvailabilityMarkDto... marks) {
        PollDateDto day = new PollDateDto();
        day.setId(dayId);
        day.setAvailabilityMarks(List.of(marks));
        return day;
    }

    private static int countMarks(List<PollDateDto> days) {
        return days.stream().mapToInt(d -> d.getAvailabilityMarks().size()).sum();
    }

    private void expect(String label, Class<? extends Exception> expected, Runnable action) {
        try {
            action.run();
            System.out.println("   ERROR: " + label + " did not throw an exception");
        } catch (Exception e) {
            if (expected.isInstance(e)) {
                System.out.println("   OK: " + label + " -> " + e.getMessage());
            } else {
                System.out.println("   ERROR: " + label + " threw " + e);
            }
        }
    }

    private void section(String title) {
        System.out.println();
        System.out.println("=== " + title + " ===");
    }

    private void printPoll(AvailabilityPollDto poll) {
        System.out.println("   Poll " + poll.getId() + ": " + poll.getStartTime() + "-" + poll.getEndTime()
                + " (" + poll.getTimeZoneId() + ")");
        for (PollDateDto day : poll.getPollDates()) {
            System.out.println("   - " + day.getDay() + " (" + day.getAvailabilityMarks().size() + " marks)");
            for (AvailabilityMarkDto mark : day.getAvailabilityMarks()) {
                System.out.println("       " + names.get(mark.getUser().getId()) + ": "
                        + mark.getStartTime() + "-" + mark.getEndTime());
            }
        }
    }

    private void printUserMarks(String label, List<PollDateDto> days) {
        System.out.println("   " + label);
        boolean any = false;
        for (PollDateDto day : days) {
            for (AvailabilityMarkDto mark : day.getAvailabilityMarks()) {
                any = true;
                System.out.println("     " + day.getDay() + "  " + names.get(mark.getUser().getId()) + ": "
                        + mark.getStartTime() + "-" + mark.getEndTime());
            }
        }
        if (!any) {
            System.out.println("     (none)");
        }
    }

    private void printSuggestions(String label, List<DateSuggestionDto> suggestions) {
        System.out.println("   " + label);
        for (DateSuggestionDto s : suggestions) {
            System.out.println("     " + s.getStart().toLocalDate() + " "
                    + s.getStart().toLocalTime() + "-" + s.getEnd().toLocalTime()
                    + "  " + s.getAvailableCount() + " user(s): " + nameList(s.getUserIds()));
        }
    }

    private String nameList(Set<UUID> userIds) {
        return userIds.stream().map(names::get).sorted().collect(Collectors.joining(", "));
    }
}