/** The backend writes its messages without a full stop; every message the app shows ends with one. */
export function withFullStop(message: string): string {
  const trimmed = message.trim();

  return /[.!?]$/.test(trimmed) ? trimmed : `${trimmed}.`;
}
