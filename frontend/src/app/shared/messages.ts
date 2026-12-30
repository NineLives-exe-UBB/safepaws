import { HttpErrorResponse } from '@angular/common/http';
import { FormGroup } from '@angular/forms';

/** One entry of `fieldErrors` in an error answer of the backend. */
interface FieldError {
  field: string;
  message: string;
}

/** The backend writes its messages without a full stop; every message the app shows ends with one. */
export function withFullStop(message: string): string {
  const trimmed = message.trim();

  return /[.!?]$/.test(trimmed) ? trimmed : `${trimmed}.`;
}

/**
 * The statuses whose `message` the backend writes for the person reading it: the validation
 * errors, the refusals and the payment answers. Everything else (a missing route, a crash)
 * carries whatever text the framework produced, which is not meant to be shown, so those
 * fall back to the wording of the page.
 */
const MESSAGE_IS_FOR_THE_USER = [400, 401, 402, 403, 409];

/**
 * What the backend says went wrong (its field errors, or else its message), ready to be shown.
 * The fallback is used when it says nothing, when it cannot be reached, and when the answer is
 * one whose message is not written for the person, so that internals never reach the screen.
 */
export function backendErrorMessage(error: unknown, fallback: string): string {
  if (!(error instanceof HttpErrorResponse)) {
    return fallback;
  }

  const fieldErrors: FieldError[] = error.error?.fieldErrors ?? [];

  if (fieldErrors.length > 0) {
    return fieldErrors.map(({ message }) => withFullStop(message)).join(' ');
  }

  if (!MESSAGE_IS_FOR_THE_USER.includes(error.status)) {
    return fallback;
  }

  const message: unknown = error.error?.message;

  return typeof message === 'string' && message.trim() ? withFullStop(message) : fallback;
}

/**
 * Puts every field error of a 400 under its field, as the `server` error. Returns false when none
 * matched a field, so the page shows a general message instead. `aliases` sends a backend field to
 * other form fields, e.g. `coordinates` to the latitude and the longitude.
 */
export function showFieldErrors(
  form: FormGroup,
  error: unknown,
  aliases: Record<string, string[]> = {},
): boolean {
  if (!(error instanceof HttpErrorResponse) || error.status !== 400) {
    return false;
  }

  const fieldErrors: FieldError[] = error.error?.fieldErrors ?? [];
  let shown = false;

  for (const { field, message } of fieldErrors) {
    for (const name of aliases[field] ?? [field]) {
      const control = form.get(name);

      if (control) {
        control.setErrors({ ...control.errors, server: withFullStop(message) });
        control.markAsTouched();
        shown = true;
      }
    }
  }

  return shown;
}
