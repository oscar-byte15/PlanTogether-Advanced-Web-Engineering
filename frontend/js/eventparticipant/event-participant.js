import {
    getParticipantsRest,
    getParticipantsGraphQL
} from "../api/event-participant-api.js";

import {
    renderParticipants,
    showParticipantsMessage
} from "./event-participant-view.js";

// Obtain the event ID from the URL
const params = new URLSearchParams(window.location.search);

const eventId = params.get("eventId");

// Obtain HTML elements
const apiSelector = document.getElementById("api-selector");

const eventIdElement = document.getElementById("event-id");

// Load participants
async function loadParticipants() {

    if (!eventId) {

        showParticipantsMessage(
            "No event ID was provided."
        );

        apiSelector.disabled = true;

        return;
    }

    eventIdElement.textContent = `Event ID: ${eventId}`;

    const selectedApi = apiSelector.value;

    apiSelector.disabled = true;

    showParticipantsMessage("Loading participants...");

    try {

        let participants;

        if (selectedApi === "rest") {

            participants = await getParticipantsRest(eventId);

        } else {

            participants = await getParticipantsGraphQL(eventId);

        }

        renderParticipants(participants);

    } catch (error) {

        renderParticipants([]);

        showParticipantsMessage(
            `Failed to load participants: ${error.message}`
        );

        console.error(error);

    } finally {

        apiSelector.disabled = false;
    }
}

// Reload participants when the API changes
apiSelector.addEventListener("change", loadParticipants);

// Initial loading
loadParticipants();