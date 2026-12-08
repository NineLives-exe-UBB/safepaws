import { HttpErrorResponse } from '@angular/common/http';

/** The backend writes its messages without a full stop; every message the app shows ends with one. */
export function withFullStop(message: string): string {
  const trimmed = message.trim();

  return /[.!?]$/.test(trimmed) ? trimmed : `${trimmed}.`;
}

/**
 * What the backend says went wrong (its field errors, or else its message), ready to be shown.
 * The fallback is used when it says nothing, for example when it cannot be reached.
 */
export function backendErrorMessage(error: unknown, fallback: string): string {
  if (!(error instanceof HttpErrorResponse)) {
    return fallback;
  }

  const fieldErrors: { message: string }[] = error.error?.fieldErrors ?? [];

  if (fieldErrors.length > 0) {
    return fieldErrors.map(({ message }) => withFullStop(message)).join(' ');
  }

  const message: unknown = error.error?.message;

  return typeof message === 'string' && message.trim() ? withFullStop(message) : fallback;
}
