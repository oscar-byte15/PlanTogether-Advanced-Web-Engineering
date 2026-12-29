import { SLOT_MINUTES, slotKey } from "./availability-model.js";
import {
  formatDateTimeTime,
  formatDayLong,
  formatDayShort,
  formatTimeFromMinutes,
  minutesToHHmm,
} from "../shared/time-utils.js";

const MAX_HEATMAP_LEVEL = 4;

const pollCardTitleEl = document.getElementById("poll-card-title");
const pollCardSubtitleEl = document.getElementById("poll-card-subtitle");
const pollBodyEl = document.getElementById("poll-body");
const pageTitleEl = document.getElementById("poll-page-title");
const breadcrumbTitleEl = document.getElementById("breadcrumb-poll-title");

const bestFitCardEl = document.getElementById("best-fit-card");
const bestFitTitleEl = document.getElementById("best-fit-title");
const secondBestEl = document.getElementById("second-best-text");

const myHeadEl = document.getElementById("my-availability-head");
const myBodyEl = document.getElementById("my-availability-body");

const overlapHeadEl = document.getElementById("overlap-head");
const overlapBodyEl = document.getElementById("overlap-body");

export function showLoadingState(message = "Loading availability poll...") {
  pollCardTitleEl.textContent = message;
  pollCardTitleEl.classList.remove("status--error");
  pollCardSubtitleEl.hidden = true;
  pollBodyEl.hidden = true;
}

export function showErrorState(message) {
  pollCardTitleEl.textContent = message;
  pollCardTitleEl.classList.add("status--error");
  pollCardSubtitleEl.hidden = true;
  pollBodyEl.hidden = true;
}

export function showAvailabilityPageContent() {
  pollCardTitleEl.textContent = "Find the perfect time";
  pollCardTitleEl.classList.remove("status--error");
  pollCardSubtitleEl.hidden = false;
  pollBodyEl.hidden = false;
}

export function renderPageTitle(title) {
  document.title = `${title} – PlanTogether`;
  pageTitleEl.textContent = title;
  breadcrumbTitleEl.textContent = title;
}

function createHeaderCell(text) {
  const th = document.createElement("th");
  th.scope = "col";
  th.textContent = text;
  return th;
}

function renderTableHeader(theadEl, pollDates) {
  const row = document.createElement("tr");
  row.appendChild(createHeaderCell("Time"));

  for (const day of pollDates) {
    row.appendChild(createHeaderCell(formatDayShort(day.day)));
  }

  theadEl.replaceChildren(row);
}

function createSlotHeaderCell(slotMinutes) {
  const th = document.createElement("th");
  th.scope = "row";
  th.textContent = `${formatTimeFromMinutes(slotMinutes)} – ${formatTimeFromMinutes(slotMinutes + SLOT_MINUTES)}`;
  return th;
}

function renderSlotGrid(headEl, bodyEl, pollDates, slotStarts, createCell) {
  renderTableHeader(headEl, pollDates);

  const rows = slotStarts.map((slotMinutes) => {
    const row = document.createElement("tr");
    row.appendChild(createSlotHeaderCell(slotMinutes));

    const slotHHmm = minutesToHHmm(slotMinutes);
    for (const day of pollDates) {
      row.appendChild(createCell(day, slotHHmm, slotMinutes));
    }
    return row;
  });

  bodyEl.replaceChildren(...rows);
}

export function renderMyAvailabilityTable(pollDates, slotStarts, checkedSlots) {
  renderSlotGrid(
    myHeadEl,
    myBodyEl,
    pollDates,
    slotStarts,
    (day, hhmm, minutes) => {
      const cell = document.createElement("td");
      cell.className = "table__cell";

      const checkbox = document.createElement("input");
      checkbox.type = "checkbox";
      checkbox.checked = checkedSlots.has(slotKey(day.day, hhmm));
      checkbox.setAttribute(
        "aria-label",
        `${formatDayShort(day.day)}, ${formatTimeFromMinutes(minutes)}`,
      );

      cell.appendChild(checkbox);
      return cell;
    },
  );
}

export function renderOverlapTable(pollDates, slotStarts, overlapMap) {
  renderSlotGrid(
    overlapHeadEl,
    overlapBodyEl,
    pollDates,
    slotStarts,
    (day, hhmm) => {
      const count = overlapMap.get(slotKey(day.day, hhmm)) ?? 0;

      const cell = document.createElement("td");
      cell.className = `table__cell lvl-${Math.min(count, MAX_HEATMAP_LEVEL)}`;
      cell.textContent = count > 0 ? String(count) : "";
      return cell;
    },
  );
}

function describeSuggestionWindow({ start, end }) {
  return `${formatDayLong(start)}, between ${formatDateTimeTime(start)} and ${formatDateTimeTime(end)}`;
}

export function renderSuggestions(suggestions) {
  if (!suggestions || suggestions.length === 0) {
    bestFitCardEl.hidden = true;
    bestFitTitleEl.textContent = "";
    secondBestEl.hidden = true;
    secondBestEl.textContent = "";
    return;
  }

  const best = suggestions[0];
  const peopleVerb = best.availableCount === 1 ? "person is" : "people are";
  bestFitCardEl.hidden = false;
  bestFitTitleEl.textContent = `${best.availableCount} ${peopleVerb} available on ${describeSuggestionWindow(best)}.`;

  if (suggestions.length > 1) {
    const second = suggestions[1];
    secondBestEl.hidden = false;
    secondBestEl.textContent = `Second-best option: ${describeSuggestionWindow(second)}.`;
  } else {
    secondBestEl.hidden = true;
    secondBestEl.textContent = "";
  }
}
