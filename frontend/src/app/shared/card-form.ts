import { AbstractControl, ValidationErrors } from '@angular/forms';

/** The card fields of the demo payments: the boost and the SafePaws Tag orders. */
export const CARD_DIGITS = 16;
export const EXPIRY_PATTERN = /^(0[1-9]|1[0-2])\/\d{2}$/;

export function onlyDigits(value: string): string {
  return value.replace(/\D/g, '');
}

/** 16 digits; the spaces of the groups do not count. */
export function cardNumberValidator({ value }: AbstractControl<string>): ValidationErrors | null {
  return !value || onlyDigits(value).length === CARD_DIGITS ? null : { cardNumber: true };
}

/** The email is optional, but what is typed has to look like an address. */
export function emailValidator({ value }: AbstractControl<string>): ValidationErrors | null {
  const email = value?.trim();

  return !email || /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email) ? null : { email: true };
}

/** Shows the digits in groups of 4, keeping the cursor after the digit it was after. */
export function formatCardNumberInput(input: HTMLInputElement): string {
  const cursor = input.selectionStart ?? input.value.length;
  const digitsBefore = onlyDigits(input.value.slice(0, cursor)).length;
  const formatted = onlyDigits(input.value)
    .slice(0, CARD_DIGITS)
    .replace(/(\d{4})(?=\d)/g, '$1 ');

  input.value = formatted;

  const position = digitsBefore + Math.floor(Math.max(digitsBefore - 1, 0) / 4);
  input.setSelectionRange(position, position);

  return formatted;
}

/** Puts the slash of MM/YY in by itself. */
export function formatExpiryInput(input: HTMLInputElement): string {
  const digits = onlyDigits(input.value).slice(0, 4);
  const formatted = digits.length > 2 ? `${digits.slice(0, 2)}/${digits.slice(2)}` : digits;

  input.value = formatted;

  return formatted;
}
