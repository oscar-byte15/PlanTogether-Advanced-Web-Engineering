package de.fhdo.PlanTogether.controllers;

import de.fhdo.PlanTogether.dto.availabilitypoll.AvailabilityPollDto;
import de.fhdo.PlanTogether.services.availabilitypoll.AvailabilityAnalysisService;
import de.fhdo.PlanTogether.services.availabilitypoll.AvailabilityPollService;
import de.fhdo.PlanTogether.services.availabilitypoll.AvailabilityViewAdapter;
import de.fhdo.PlanTogether.services.availabilitypoll.TimeRanges;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.UUID;

@Controller
@RequestMapping("/availability/{pollId}")
public class AvailabilityPollViewController {

    private final AvailabilityPollService pollService;
    private final AvailabilityAnalysisService analysisService;
    private final AvailabilityViewAdapter viewAdapter;

    public AvailabilityPollViewController(AvailabilityPollService pollService,
                                          AvailabilityAnalysisService analysisService,
                                          AvailabilityViewAdapter viewAdapter) {
        this.pollService = pollService;
        this.analysisService = analysisService;
        this.viewAdapter = viewAdapter;
    }

    @GetMapping
    public String showPage(@PathVariable UUID pollId,
                           @RequestParam UUID userId,
                           Model model) {
        AvailabilityPollDto poll = pollService.getPollById(pollId);

        model.addAttribute("poll", poll);
        model.addAttribute("userId", userId);
        model.addAttribute("slotStarts", TimeRanges.slotStarts(poll.getStartTime(), poll.getEndTime()));
        model.addAttribute("checkedSlots", viewAdapter.checkedSlots(pollId, userId));
        model.addAttribute("overlap", viewAdapter.overlapByDayAndTime(pollId));
        model.addAttribute("suggestions", analysisService.suggest(pollId, 3));
        return "availability";
    }

    @PostMapping
    public String save(@PathVariable UUID pollId,
                       @RequestParam UUID userId,
                       @RequestParam(name = "slots", required = false) List<String> slots,
                       RedirectAttributes redirect) {
        viewAdapter.saveFromCheckboxes(pollId, userId, slots == null ? List.of() : slots);
        redirect.addAttribute("userId", userId);
        return "redirect:/availability/{pollId}";
    }
}
