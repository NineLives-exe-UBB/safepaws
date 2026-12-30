import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';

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

/**
 * The password rules of the backend (PasswordRules.java): at least 8 characters, one uppercase
 * letter, one digit and one special character. Special means anything that is not a letter or
 * a digit, so "ă" is a letter, not a special character. Unicode classes, like the backend's.
 */
export const PASSWORD_PATTERN = /^(?=.*\p{Lu})(?=.*\p{Nd})(?=.*[^\p{L}\p{Nd}]).{8,}$/u;

export interface PasswordRule {
  label: string;
  valid: boolean;
}

/** Each rule of PASSWORD_PATTERN on its own, to tick them while the user types. */
export function checkPasswordRules(password: string): PasswordRule[] {
  return [
    { label: 'At least 8 characters.', valid: password.length >= 8 },
    { label: 'One uppercase letter.', valid: /\p{Lu}/u.test(password) },
    { label: 'One digit.', valid: /\p{Nd}/u.test(password) },
    { label: 'One special character.', valid: /[^\p{L}\p{Nd}]/u.test(password) },
  ];
}

/** On a form group: the password and its confirmation are the same. Nothing until both are typed. */
export function passwordsMatchValidator(
  passwordField: string,
  confirmationField: string,
): ValidatorFn {
  return (group: AbstractControl): ValidationErrors | null => {
    const password = group.get(passwordField)?.value;
    const confirmation = group.get(confirmationField)?.value;

    if (!password || !confirmation) {
      return null;
    }

    return password === confirmation ? null : { passwordsMismatch: true };
  };
}

/**
 * Something@something.something, the same as the backend. Empty passes: Validators.required
 * reports it where the email is required, and it is optional in the checkouts.
 */
export function emailValidator({ value }: AbstractControl<string>): ValidationErrors | null {
  const email = value?.trim();

  return !email || /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email) ? null : { email: true };
}
