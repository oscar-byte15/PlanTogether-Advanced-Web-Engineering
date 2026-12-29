import { fetchJson } from "./http-client.js";

const BASE_URL = "http://localhost:8080";
const GROUP_OVERVIEW_QUERY = `
  query PollGroupOverview($eventId: ID!, $pollId: ID!) {
    getPoll(eventId: $eventId) {
      event {
        title
      }
    }
    getGroupMarks(pollId: $pollId) {
      start
      end
      availableCount
    }
    getSuggestions(pollId: $pollId, max: 2) {
      start
      end
      timeZoneId
      availableCount
    }
  }
`;

export async function fetchDemoContext() {
  return fetchJson(`${BASE_URL}/api/availability-poll/demo`);
}

export async function fetchPollByEventId(eventId) {
  return fetchJson(
    `${BASE_URL}/api/availability-poll/events/${encodeURIComponent(eventId)}`,
  );
}

export async function fetchGroupOverview(eventId, pollId) {
  const result = await fetchJson(`${BASE_URL}/graphql`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
    },
    body: JSON.stringify({
      query: GROUP_OVERVIEW_QUERY,
      variables: { eventId, pollId },
    }),
    graphql: true,
  });

  return result.data;
}
