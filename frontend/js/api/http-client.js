function parseJsonSafe(rawBody) {
  if (!rawBody.trim()) {
    return null;
  }
  try {
    return JSON.parse(rawBody);
  } catch {
    return null;
  }
}

export async function fetchJson(url, { graphql = false, ...fetchOptions } = {}) {
  const response = await fetch(url, fetchOptions);
  const rawBody = await response.text();
  const payload = parseJsonSafe(rawBody);

  if (!response.ok) {
    const message =
      payload?.detail ||
      payload?.message ||
      payload?.title ||
      `Request failed (${response.status})`;
    throw new Error(message);
  }

  if (!rawBody.trim()) {
    throw new Error("Server returned an empty response.");
  }

  if (payload === null || typeof payload !== "object") {
    throw new Error("Server returned invalid JSON.");
  }

  if (Array.isArray(payload.errors) && payload.errors.length > 0) {
    throw new Error(payload.errors[0].message || "GraphQL request failed.");
  }

  if (graphql && (!payload.data || typeof payload.data !== "object")) {
    throw new Error("GraphQL response is missing data.");
  }

  return payload;
}
