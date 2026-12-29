// Display feedback messages
export function showParticipantsMessage(message) {

    const messageElement = document.getElementById(
        "participants-message"
    );

    messageElement.textContent = message;
}

// Render participants dynamically
export function renderParticipants(participants) {

    const list = document.getElementById(
        "participants-list"
    );

    // Clear previous participants
    list.replaceChildren();

    // Handle empty results
    if (participants.length === 0) {

        showParticipantsMessage(
            "No participants have been invited yet."
        );

        return;
    }

    // Clear previous feedback messages
    showParticipantsMessage("");

    // Create HTML elements for each participant
    participants.forEach(participant => {

        const item = document.createElement("li");

        item.className = "participant-manager__item";

        const name = document.createElement("span");

        name.className = "participant-manager__name";

        name.textContent = participant.userId;

        const status = document.createElement("span");

        status.className = "participant-manager__status";

        status.textContent = participant.status;

        // Apply the corresponding status style
        switch (participant.status) {

            case "CONFIRMED":
                status.classList.add(
                    "participant-manager__status--confirmed"
                );
                break;

            case "PENDING":
                status.classList.add(
                    "participant-manager__status--pending"
                );
                break;

            case "DECLINED":
                status.classList.add(
                    "participant-manager__status--declined"
                );
                break;
        }

        // Assemble participant item
        item.appendChild(name);

        item.appendChild(status);

        // Add participant to the list
        list.appendChild(item);
    });
}