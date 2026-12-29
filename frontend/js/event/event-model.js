export function normalizePage({ events, groups }) {
  if (!Array.isArray(events) || !Array.isArray(groups)) {
    throw new Error("Missing event or group list");
  }
  const names = new Map(groups.map(group => [group.id, group.name]));
  const rows = events.map(event => ({
    ...event,
    groupName: event.group?.name ?? names.get(event.groupId) ?? "Group unavailable"
  }));
  return { events: rows, groups };
}

// The backend sends local date-times without a time zone.
export function badge(event, now = Date.now()) {
  if (event.status === "CANCELLED") return "Cancelled";
  if (!event.startDate || !event.endDate) return "Planning";
  const start = Date.parse(event.startDate);
  const end = Date.parse(event.endDate);
  if (!Number.isFinite(start) || !Number.isFinite(end)) return "Planning";
  if (now < start) return "Upcoming";
  return now < end ? "Ongoing" : "Past";
}
