import { fetchJson } from "./http-client.js";

const BASE_URL = "http://localhost:8080";
const headers = { Accept: "application/json" };

export async function getEventsRest(upcoming = true, signal) {
  const filter = upcoming ? "?upcoming=true" : "";
  return fetchJson(BASE_URL + "/api/events" + filter, { headers, signal });
}

export async function getGroupsRest(signal) {
  return fetchJson(BASE_URL + "/api/groups", { headers, signal });
}

export async function getEventPageRest(upcoming = true, signal) {
  const [events, groups] = await Promise.all([
    getEventsRest(upcoming, signal),
    getGroupsRest(signal)
  ]);
  return { events, groups };
}

const query = `
  query MyEvents($upcoming: Boolean!) {
    events: getEvents(upcoming: $upcoming) {
      id title location startDate endDate status
      group { id name }
    }
    groups: getGroups { id name }
  }
`;

export async function getEventPageGraphQl(upcoming = true, signal) {
  const response = await fetchJson(BASE_URL + "/graphql", {
    graphql: true,
    method: "POST",
    headers: { ...headers, "Content-Type": "application/json" },
    body: JSON.stringify({ query, variables: { upcoming } }),
    signal
  });
  return response.data;
}

// Check whether an availability poll exists for an event
export async function hasAvailabilityPoll(eventId, signal) {
  const url = BASE_URL + "/api/availability-poll/events/" + encodeURIComponent(eventId);

  const response = await fetch(url, {
    method: "HEAD",
    headers,
    cache: "no-store",
    signal: signal ? AbortSignal.any([signal, AbortSignal.timeout(10000)]) : AbortSignal.timeout(10000)
  });

  if (response.status === 404) return false;

  if (!response.ok) {
    throw new Error("Poll lookup failed");
  }

  return true;
}
