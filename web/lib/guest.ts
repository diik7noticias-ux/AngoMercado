export const GUEST_ID_STORAGE_KEY = "konexao_guest_id";

function generateGuestId(): string {
  if (typeof crypto !== "undefined" && typeof crypto.getRandomValues === "function") {
    const bytes = new Uint8Array(16);
    crypto.getRandomValues(bytes);
    const hex = Array.from(bytes, (b) => b.toString(16).padStart(2, "0")).join("");
    return `web_${hex}`;
  }
  const rand =
    Math.random().toString(36).slice(2, 18) +
    Math.random().toString(36).slice(2, 18);
  return `web_${rand.slice(0, 32)}`;
}

export function getOrCreateGuestId(): string {
  if (typeof window === "undefined") return "";
  try {
    const existing = window.localStorage.getItem(GUEST_ID_STORAGE_KEY)?.trim();
    if (existing && /^web_[a-zA-Z0-9_-]{8,64}$/.test(existing)) {
      return existing;
    }
    const created = generateGuestId();
    window.localStorage.setItem(GUEST_ID_STORAGE_KEY, created);
    return created;
  } catch {
    return generateGuestId();
  }
}
