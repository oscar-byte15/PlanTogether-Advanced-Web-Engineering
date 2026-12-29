import { hasAvailabilityPoll } from "../api/event-api.js";
import { badge } from "./event-model.js";

const list = document.querySelector("#event-list");
const groups = document.querySelector("#group-list");
const message = document.querySelector("#event-feedback");
const groupMessage = document.querySelector("#group-feedback");
const action = document.querySelector("#event-action");
const day = new Intl.DateTimeFormat("en-US", { month: "short" });
const when = new Intl.DateTimeFormat("en-US", { dateStyle: "medium", timeStyle: "short" });

function element(tag, classes, text) {
  const node = document.createElement(tag);
  node.className = classes;
  if (text != null) node.textContent = text;
  return node;
}

export function showDate() {
  const now = new Date();
  const date = document.querySelector("#current-date");
  date.dateTime = [now.getFullYear(), now.getMonth() + 1, now.getDate()]
    .map(value => String(value).padStart(2, "0")).join("-");
  date.textContent = now.toLocaleDateString("en-US", { dateStyle: "full" });
}

function groupItem(group) {
  const item = element("li", "row gap-3 item");
  const initial = element("span", "tile size-sm text-xs text-bold text-muted",
    Array.from(group.name.trim())[0]?.toUpperCase() || "?");
  initial.setAttribute("aria-hidden", "true");
  item.append(initial, element("span", "event-group-name", group.name));
  return item;
}

function eventCard(event) {
  const row = element("li", "event-row");
  const card = element("article", "card event-card");
  const top = element("div", "row row-between gap-3");
  const start = new Date(event.startDate);
  const dated = event.startDate && Number.isFinite(start.getTime());
  const tile = element(dated ? "time" : "span", "tile size-xl");
  if (dated) tile.dateTime = event.startDate;
  tile.append(element("span", "text-xs text-muted", dated ? day.format(start) : "Date"),
    element("span", "text-xl text-bold", dated ? start.getDate() : "?"));
  const label = badge(event);
  top.append(tile, element("span", "badge event-status " + label.toLowerCase(), label));
  card.append(top, element("h2", "text-bold", event.title),
    element("p", "text-meta", dated ? when.format(start) : "Date not finalized"),
    element("p", "text-meta", event.groupName));
  if (event.location) card.append(element("p", "text-meta", event.location));

  const links = element("div", "row row-wrap gap-2 event-actions");
  const params = new URLSearchParams({ eventId: event.id });
  const participants = element("a", "btn", "Manage Participants");
  participants.href = "event-participants.html?" + params;
  links.append(participants);
  // Availability depends on poll existence, independently of event dates.
  links.dataset.eventId = event.id;

  card.append(links);
  row.append(card);
  return row;
}


// Cancel previous poll checks when switching filters.
let availabilityController;

async function updateAvailabilityLinks() {
  availabilityController?.abort();

  const controller = new AbortController();
  availabilityController = controller;

  const containers = Array.from(
    list.querySelectorAll(".event-actions[data-event-id]")
  );

  let nextIndex = 0;

  async function checkNextPoll() {
    while (nextIndex < containers.length && !controller.signal.aborted) {
      const links = containers[nextIndex++];
      const eventId = links.dataset.eventId;

      try {
        const exists = await hasAvailabilityPoll(
          eventId,
          controller.signal
        );

        if (controller.signal.aborted || !links.isConnected) {
          continue;
        }

        if (exists) {
          const availability = element("a", "btn", "Availability");

          const params = new URLSearchParams({ eventId });

          availability.href = "availability.html?" + params;

          links.append(availability);
        }
      } catch (error) {
        if (!controller.signal.aborted && links.isConnected) {
          console.warn("Unable to check availability:", error.message);

          const warning = element(
            "span",
            "text-meta",
            "Availability temporarily unavailable."
          );

          warning.setAttribute("role", "status");
          links.append(warning);
        }
      }
    }
  }

  // Limit concurrent requests to four.
  const workerCount = Math.min(4, containers.length);

  const workers = Array.from(
    { length: workerCount },
    () => checkNextPoll()
  );

  await Promise.all(workers);

  if (!controller.signal.aborted) {
    list.dataset.pollsReady = "true";
  }
}

export function loading(filter) {
  availabilityController?.abort();
  for (const button of document.querySelectorAll("#event-filters button")) {
    const selected = button.dataset.filter === filter;
    button.classList.toggle("btn--primary", selected);
    button.setAttribute("aria-pressed", String(selected));
  }
  action.hidden = true;
  list.replaceChildren();
  list.setAttribute("aria-busy", "true");
  message.textContent = "Loading events…";
  groupMessage.textContent = groups.children.length ? "" : "Loading groups…";
}

export function renderPage({ events, groups: allGroups }, filter) {
  groups.replaceChildren(...allGroups.map(groupItem));
  groupMessage.textContent = allGroups.length ? "" : "No groups found.";
  list.replaceChildren(...events.map(eventCard));
  list.dataset.pollsReady = "false";
  void updateAvailabilityLinks();
  list.setAttribute("aria-busy", "false");
  const upcoming = filter === "upcoming";
  message.textContent = events.length ? "" :
    (upcoming ? "No upcoming events." : "No events found.");
  action.hidden = events.length > 0 || !upcoming;
  action.textContent = "View all events";
  action.dataset.action = "all";
}

export function showFailure() {
  list.setAttribute("aria-busy", "false");
  message.textContent = "Could not load events. Check your connection and try again.";
  groupMessage.textContent = groups.children.length ? "" : "Groups unavailable.";
  action.dataset.action = "retry";
  action.textContent = "Retry";
  action.hidden = false;
}
