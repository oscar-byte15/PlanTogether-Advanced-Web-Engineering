const SHORT_DAY_FORMATTER = new Intl.DateTimeFormat("en-US", {
  weekday: "short",
  month: "short",
  day: "numeric",
});

const LONG_DAY_FORMATTER = new Intl.DateTimeFormat("en-US", {
  weekday: "long",
  month: "long",
  day: "numeric",
});

function parseIsoDate(isoDate) {
  const [year, month, day] = isoDate.split("-").map(Number);
  return new Date(year, month - 1, day);
}

export function toMinutes(timeStr) {
  const [hours, minutes] = timeStr.slice(0, 5).split(":").map(Number);
  return hours * 60 + minutes;
}

export function minutesToHHmm(totalMinutes) {
  const hours = Math.floor(totalMinutes / 60);
  const minutes = totalMinutes % 60;
  return `${String(hours).padStart(2, "0")}:${String(minutes).padStart(2, "0")}`;
}

export function formatTimeFromMinutes(totalMinutes) {
  const hours24 = Math.floor(totalMinutes / 60);
  const minutes = totalMinutes % 60;
  const period = hours24 >= 12 ? "PM" : "AM";
  const hours12 = hours24 % 12 === 0 ? 12 : hours24 % 12;
  return `${hours12}:${String(minutes).padStart(2, "0")} ${period}`;
}

export function formatDayShort(isoDate) {
  return SHORT_DAY_FORMATTER.format(parseIsoDate(isoDate));
}

export function formatDayLong(isoDateTime) {
  const [datePart] = isoDateTime.split("T");
  return LONG_DAY_FORMATTER.format(parseIsoDate(datePart));
}

export function formatDateTimeTime(isoDateTime) {
  const [, timePart] = isoDateTime.split("T");
  return formatTimeFromMinutes(toMinutes(timePart));
}
