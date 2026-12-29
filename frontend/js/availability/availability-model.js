import { minutesToHHmm, toMinutes } from "../shared/time-utils.js";

export const SLOT_MINUTES = 30;

export function slotKey(day, hhmm) {
  return `${day}|${hhmm}`;
}

// Poll DTO has only startTime/endTime
// create the 30-minute slots for the grid
export function buildSlotStarts(startTime, endTime) {
  const startMin = toMinutes(startTime);
  const endMin = toMinutes(endTime);
  const slotStarts = [];

  for (
    let minute = startMin;
    minute + SLOT_MINUTES <= endMin;
    minute += SLOT_MINUTES
  ) {
    slotStarts.push(minute);
  }

  return slotStarts;
}

// Backend omits slots with 0 available users
// index non-empty slots for O(1) lookup.
export function buildOverlapMap(groupMarks) {
  const overlapMap = new Map();

  for (const slot of groupMarks) {
    const [datePart, timePart] = slot.start.split("T");
    overlapMap.set(
      slotKey(datePart, timePart.slice(0, 5)),
      slot.availableCount,
    );
  }

  return overlapMap;
}

// dummy data for "your availability table"
export function buildDemoCheckedSlots(pollDates, slotStarts) {
  const checkedSlots = new Set();

  const checkRange = (day, fromIndex, toIndex) => {
    if (!day) return;
    for (const slotMinutes of slotStarts.slice(fromIndex, toIndex)) {
      checkedSlots.add(slotKey(day.day, minutesToHHmm(slotMinutes)));
    }
  };

  checkRange(pollDates[0], 2, 6);
  checkRange(pollDates[1], 1, 5);

  return checkedSlots;
}
