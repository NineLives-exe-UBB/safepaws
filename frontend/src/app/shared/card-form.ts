import { AbstractControl, ValidationErrors, ValidatorFn, Validators } from '@angular/forms';

import { CardDetails } from '../models/payment.model';

/** The card fields of the demo payments: the boost and the SafePaws Tag orders. */
export const CARD_DIGITS = 16;
export const EXPIRY_PATTERN = /^(0[1-9]|1[0-2])\/\d{2}$/;
export const CVC_PATTERN = /^\d{3}$/;

/** The card fields of a checkout form, as the user typed them. */
export interface CardFormValue {
  holderName: string;
  cardNumber: string;
  expiry: string;
  cvc: string;
}

export type CardField = keyof CardFormValue;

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

/** The same rules for every card form; the tag checkout turns them on only for a card payment. */
export const CARD_VALIDATORS: Record<CardField, ValidatorFn[]> = {
  holderName: [Validators.required, Validators.pattern(/\S/)],
  cardNumber: [Validators.required, cardNumberValidator],
  expiry: [Validators.required, Validators.pattern(EXPIRY_PATTERN)],
  cvc: [Validators.required, Validators.pattern(CVC_PATTERN)],
};

/** What the backend expects: digits only, the year with the century, the name without spaces around it. */
export function toCardDetails({ holderName, cardNumber, expiry, cvc }: CardFormValue): CardDetails {
  const [month, year] = expiry.split('/');

  return {
    cardNumber: onlyDigits(cardNumber),
    holderName: holderName.trim(),
    expMonth: Number(month),
    expYear: 2000 + Number(year),
    cvc,
  };
}
