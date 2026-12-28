import { AbstractControl, ValidationErrors } from '@angular/forms';

/**
 * The same as the backend: the display name is trimmed, then it must have 2 to 50 characters.
 * A name of only spaces counts as empty, so it gets "is required".
 */
export function displayNameValidator({ value }: AbstractControl<string>): ValidationErrors | null {
  const name = (value ?? '').trim();

  if (!name) {
    // empty is already Validators.required's error; only spaces is the same as empty
    return value ? { required: true } : null;
  }

  return name.length >= 2 && name.length <= 50 ? null : { displayNameLength: true };
}
