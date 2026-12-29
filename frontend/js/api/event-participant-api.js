import { fetchJson } from "./http-client.js";

const BASE_URL = "http://localhost:8080";

// GraphQL query
const PARTICIPANTS_QUERY = `
    query GetParticipants($eventId: ID!) {
        getParticipants(eventId: $eventId) {
            id
            eventId
            userId
            status
        }
    }
`;

// REST API
export async function getParticipantsRest(eventId) {

    const url = `${BASE_URL}/api/events/${eventId}/participants`;

    const participants = await fetchJson(url);

    return participants;
}

// GraphQL API
export async function getParticipantsGraphQL(eventId) {

    const result = await fetchJson(`${BASE_URL}/graphql`, {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        body: JSON.stringify({
            query: PARTICIPANTS_QUERY,
            variables: { eventId }
        }),
        graphql: true
    });

    return result.data.getParticipants;
}