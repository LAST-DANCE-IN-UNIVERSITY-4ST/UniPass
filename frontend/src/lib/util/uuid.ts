/**
 * Safe UUID generator that works both in Secure Context (localhost / HTTPS)
 * and Insecure Context (HTTP across LAN on mobile devices).
 */
export function generateUUID(): string {
  if (typeof crypto !== "undefined" && typeof crypto.randomUUID === "function") {
    return crypto.randomUUID();
  }
  // Fallback an toàn cho trình duyệt di động truy cập qua HTTP IP
  return "xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx".replace(/[xy]/g, (c) => {
    const r = (Math.random() * 16) | 0;
    const v = c === "x" ? r : (r & 0x3) | 0x8;
    return v.toString(16);
  });
}

