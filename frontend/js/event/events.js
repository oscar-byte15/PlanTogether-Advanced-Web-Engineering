import { getEventPageRest, getEventPageGraphQl } from "../api/event-api.js";
import { normalizePage } from "./event-model.js";
import { showDate, loading, renderPage, showFailure } from "./event-view.js";

const params = new URLSearchParams(location.search);
const readPage = params.get("api") === "rest" ? getEventPageRest : getEventPageGraphQl;
let filter = "upcoming";
let current;

async function load(next) {
  // A slow response from an earlier filter must never replace a newer result.
  current?.abort();
  const request = new AbortController();
  current = request;
  filter = next;
  loading(filter);
  const timeout = setTimeout(() => request.abort(), 15000);
  try {
    const result = await readPage(next === "upcoming", request.signal);
    if (current === request) renderPage(normalizePage(result), next);
  } catch (error) {
    if (current === request) {
      console.error("My Events request failed", error.message);
      showFailure();
    }
  } finally {
    clearTimeout(timeout);
  }
}

for (const button of document.querySelectorAll("#event-filters button")) {
  button.addEventListener("click", () => load(button.dataset.filter));
}
document.querySelector("#event-action").addEventListener("click", event => {
  load(event.currentTarget.dataset.action === "all" ? "all" : filter);
});
showDate();
load(filter);
