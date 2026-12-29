import {
  fetchDemoContext,
  fetchGroupOverview,
  fetchPollByEventId,
} from "../api/availability-api.js";
import {
  buildOverlapMap,
  buildDemoCheckedSlots,
  buildSlotStarts,
} from "./availability-model.js";
import {
  renderMyAvailabilityTable,
  renderOverlapTable,
  renderPageTitle,
  renderSuggestions,
  showErrorState,
  showLoadingState,
  showAvailabilityPageContent,
} from "./availability-view.js";

const state = {
  eventId: null,
  userId: null,
  poll: null,
  slotStarts: [],
};

// Backend generates entity UUIDs dynamically at startup
// use eventId and userId from URL or demo data (fallback)
async function resolveContext() {
  const params = new URLSearchParams(window.location.search);
  state.eventId = params.get("eventId");
  state.userId = params.get("userId");

  if (!state.eventId || !state.userId) {
    const demo = await fetchDemoContext();
    state.eventId = state.eventId || demo.eventId;
    state.userId = state.userId || demo.userId;
  }

  if (!state.eventId || !state.userId) {
    throw new Error("Missing eventId or userId.");
  }
}

async function loadPageData() {
  state.poll = await fetchPollByEventId(state.eventId);
  state.slotStarts = buildSlotStarts(state.poll.startTime, state.poll.endTime);

  const overview = await fetchGroupOverview(state.eventId, state.poll.id);
  const pollDates = state.poll.pollDates ?? [];

  renderPageTitle(overview.getPoll?.event?.title || "Availability Poll");
  renderSuggestions(overview.getSuggestions);
  renderMyAvailabilityTable(
    pollDates,
    state.slotStarts,
    buildDemoCheckedSlots(pollDates, state.slotStarts),
  );
  renderOverlapTable(
    pollDates,
    state.slotStarts,
    buildOverlapMap(overview.getGroupMarks ?? []),
  );
  showAvailabilityPageContent();
}

async function init() {
  showLoadingState();

  try {
    await resolveContext();
    await loadPageData();
  } catch (error) {
    showErrorState(`Could not load availability poll: ${error.message}`);
  }
}

init();
