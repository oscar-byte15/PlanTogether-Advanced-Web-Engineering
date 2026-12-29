
package de.fhdo.PlanTogether.bootstrap;

import de.fhdo.PlanTogether.entities.availabilitypoll.AvailabilityMark;
import de.fhdo.PlanTogether.entities.availabilitypoll.AvailabilityPoll;
import de.fhdo.PlanTogether.entities.availabilitypoll.PollDate;
import de.fhdo.PlanTogether.entities.event.Event;
import de.fhdo.PlanTogether.entities.group.Group;
import de.fhdo.PlanTogether.entities.user.User;

import de.fhdo.PlanTogether.repositories.EventRepository;
import de.fhdo.PlanTogether.repositories.GroupRepository;
import de.fhdo.PlanTogether.repositories.UserRepository;
import de.fhdo.PlanTogether.repositories.availabilitypoll.AvailabilityMarkRepository;
import de.fhdo.PlanTogether.repositories.availabilitypoll.AvailabilityPollRepository;

import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.UUID;

@Component
public class DummyDataBootstrap
        implements ApplicationListener<ContextRefreshedEvent> {

    private final EventRepository eventRepository;
    private final GroupRepository groupRepository;
    private final UserRepository userRepository;
    private final AvailabilityPollRepository pollRepository;
    private final AvailabilityMarkRepository markRepository;

    private UUID scratchEventId;
    private UUID eventId;
    private UUID aliceId;
    private UUID benId;
    private UUID chrisId;
    private UUID danaId;
    private UUID pollId;

    public DummyDataBootstrap(
            EventRepository eventRepository,
            GroupRepository groupRepository,
            UserRepository userRepository,
            AvailabilityPollRepository pollRepository,
            AvailabilityMarkRepository markRepository) {

        this.eventRepository = eventRepository;
        this.groupRepository = groupRepository;
        this.userRepository = userRepository;
        this.pollRepository = pollRepository;
        this.markRepository = markRepository;
    }

    @Override
    public void onApplicationEvent(
            ContextRefreshedEvent event) {

        initData();
    }

    private void initData() {

        // Prevent duplicate demo data.
        if (pollRepository.count() > 0) {
            return;
        }
        // 1. Create demonstration users.
        User alice = userRepository.save(new User());

        User ben = userRepository.save(new User());

        User chris = userRepository.save(new User());

        User dana = userRepository.save(new User());


        // 2. Create and save a group first.
        Group demoGroup = new Group(
                "Demo Group",
                "Group for availability poll testing"
        );

        demoGroup = groupRepository.save(demoGroup);

        // 3. Create an event assigned to the saved group.
        Event event = new Event();

        event.setTitle("Planning Meeting");
        event.setDescription(
                "Meeting for testing the availability poll");

        event.setLocation("Online");
        event.setGroup(demoGroup);

        // Dates remain unset while participants vote.
        event = eventRepository.save(event);

        // separate event for create/update/delete poll tests
        Event scratchEvent = eventRepository.save(
                new Event(
                        "Scratch Event",
                        null,
                        null,
                        demoGroup
                )
        );


        // ==========================================
        // Extra demo data for the My Events view
        // ==========================================

        // Create additional groups.
        Group walkingBugs = groupRepository.save(
                new Group(
                        "Walking Bugs",
                        "Outdoor activities and meetups"
                )
        );

        Group chaosTroup = groupRepository.save(
                new Group(
                        "Chaos Troup",
                        "Trips and weekend activities"
                )
        );

        Group byteSquad = groupRepository.save(
                new Group(
                        "ByteSquad",
                        "University project team"
                )
        );

        // Event 1: Sunday trail & coffee
        Event trailEvent = new Event();
        trailEvent.setTitle("Sunday trail & coffee");
        trailEvent.setDescription(
                "Enjoy a walk and coffee together");
        trailEvent.setLocation("Riverside Park");
        trailEvent.setGroup(walkingBugs);
        trailEvent.setStartDate(
                LocalDate.now().plusDays(2).atTime(9, 0));
        trailEvent.setEndDate(
                LocalDate.now().plusDays(2).atTime(12, 0));

        eventRepository.save(trailEvent);

        // Event 2: Movie Night
        Event movieEvent = new Event();
        movieEvent.setTitle("Movie Night");
        movieEvent.setDescription(
                "Watch a movie together");
        movieEvent.setLocation("Cinema");
        movieEvent.setGroup(walkingBugs);
        movieEvent.setStartDate(
                LocalDate.now().plusDays(5).atTime(19, 0));
        movieEvent.setEndDate(
                LocalDate.now().plusDays(5).atTime(22, 0));

        eventRepository.save(movieEvent);

        // Event 3: Weekend trip - date not decided
        Event tripEvent = new Event();
        tripEvent.setTitle("A weekend out of town");
        tripEvent.setDescription(
                "Plan a weekend trip together");
        tripEvent.setLocation("To be decided");
        tripEvent.setGroup(chaosTroup);

        // No start or end date yet.
        eventRepository.save(tripEvent);

        // Event 4: University project meeting
        Event projectEvent = new Event();
        projectEvent.setTitle("Project Sprint");
        projectEvent.setDescription(
                "Work together on the university project");
        projectEvent.setLocation("University Library");
        projectEvent.setGroup(byteSquad);
        projectEvent.setStartDate(
                LocalDate.now().plusDays(3).atTime(14, 0));
        projectEvent.setEndDate(
                LocalDate.now().plusDays(3).atTime(17, 0));

        eventRepository.save(projectEvent);

        // Event 5: Birthday Party
        Event birthdayEvent = new Event();
        birthdayEvent.setTitle("Birthday Party");
        birthdayEvent.setDescription(
                "Celebrate with friends");
        birthdayEvent.setLocation("Community Center");
        birthdayEvent.setGroup(walkingBugs);
        birthdayEvent.setStartDate(
                LocalDate.now().plusDays(8).atTime(16, 0));
        birthdayEvent.setEndDate(
                LocalDate.now().plusDays(8).atTime(21, 0));

        eventRepository.save(birthdayEvent);


        // 4. Create an availability poll for this event.
        LocalDate firstDay = LocalDate.now().plusDays(1);

        AvailabilityPoll poll = new AvailabilityPoll(
                LocalTime.of(9, 0),
                LocalTime.of(13, 0),
                "Europe/Berlin",
                event,
                new HashSet<>()
        );

        // 5. Add three possible dates.
        PollDate day1 = new PollDate(firstDay, poll);

        PollDate day2 = new PollDate(
                firstDay.plusDays(1), poll);

        PollDate day3 = new PollDate(
                firstDay.plusDays(2), poll);

        poll.getPollDates().add(day1);
        poll.getPollDates().add(day2);
        poll.getPollDates().add(day3);

        pollRepository.save(poll);

        // 6. Availability marks for day 1.
        markRepository.save(new AvailabilityMark(
                time(10, 0), time(12, 0),
                day1, alice));

        markRepository.save(new AvailabilityMark(
                time(11, 0), time(13, 0),
                day1, ben));

        markRepository.save(new AvailabilityMark(
                time(11, 30), time(12, 30),
                day1, chris));

        // 7. Availability marks for day 2.
        markRepository.save(new AvailabilityMark(
                time(9, 0), time(10, 30),
                day2, alice));

        markRepository.save(new AvailabilityMark(
                time(9, 30), time(11, 0),
                day2, ben));

        markRepository.save(new AvailabilityMark(
                time(10, 0), time(11, 30),
                day2, chris));

        // 8. Availability marks for day 3.
        markRepository.save(new AvailabilityMark(
                time(12, 0), time(13, 0),
                day3, alice));

        markRepository.save(new AvailabilityMark(
                time(12, 0), time(13, 0),
                day3, ben));

        // 9. Store generated IDs for demo access.
        this.scratchEventId = scratchEvent.getId();
        this.eventId = event.getId();
        this.aliceId = alice.getId();
        this.benId = ben.getId();
        this.chrisId = chris.getId();
        this.danaId = dana.getId();
        this.pollId = poll.getId();
    }

    private static LocalTime time(
            int hour, int minute) {

        return LocalTime.of(hour, minute);
    }

    public UUID getScratchEventId() {
        return scratchEventId;
    }

    public UUID getEventId() {
        return eventId;
    }

    public UUID getAliceId() {
        return aliceId;
    }

    public UUID getBenId() {
        return benId;
    }

    public UUID getChrisId() {
        return chrisId;
    }

    public UUID getDanaId() {
        return danaId;
    }

    public UUID getPollId() {
        return pollId;
    }
}
