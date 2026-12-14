import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import {
  AbstractControl,
  FormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';

import { Announcement, SPECIES_LABELS } from '../../models/announcement.model';
import { BOOST_DAYS, BOOST_PRICE_LEI } from '../../models/boost.model';
import { AnnouncementService } from '../../services/announcement.service';
import { AuthService } from '../../services/auth.service';
import { DATE_FORMAT } from '../../shared/date-format';
import { backendErrorMessage } from '../../shared/messages';

type PageState = 'loading' | 'form' | 'paid' | 'unavailable';

const CARD_DIGITS = 16;
const MAX_EMAIL_LENGTH = 255;

@Component({
  selector: 'app-boost-checkout',
  imports: [DatePipe, ReactiveFormsModule, RouterLink],
  templateUrl: './boost-checkout.html',
  styleUrl: './boost-checkout.css',
})
export class BoostCheckout {
  private readonly announcementService = inject(AnnouncementService);
  private readonly authService = inject(AuthService);
  private readonly fb = inject(FormBuilder);

  protected readonly days = BOOST_DAYS;
  protected readonly price = BOOST_PRICE_LEI;
  protected readonly dateFormat = DATE_FORMAT;

  protected readonly announcementId = Number(inject(ActivatedRoute).snapshot.paramMap.get('id'));

  protected readonly state = signal<PageState>('loading');
  protected readonly unavailableMessage = signal('');
  protected readonly announcement = signal<Announcement | null>(null);

  protected readonly paying = signal(false);
  protected readonly errorMessage = signal('');
  protected readonly boostedUntil = signal('');
  /** Where the confirmation went; empty when no email was typed. */
  protected readonly confirmationEmail = signal('');

  protected readonly title = computed(() => {
    const announcement = this.announcement();

    return announcement ? (announcement.petName ?? SPECIES_LABELS[announcement.species]) : '';
  });

  protected readonly photoUrl = computed(() =>
    this.announcementService.mainPhotoUrl(this.announcement()?.photos ?? []),
  );

  protected readonly form = this.fb.nonNullable.group({
    holderName: ['', [Validators.required, Validators.pattern(/\S/)]],
    cardNumber: ['', [Validators.required, cardNumberValidator]],
    expiry: ['', [Validators.required, Validators.pattern(/^(0[1-9]|1[0-2])\/\d{2}$/)]],
    cvc: ['', [Validators.required, Validators.pattern(/^\d{3}$/)]],
    email: ['', [emailValidator, Validators.maxLength(MAX_EMAIL_LENGTH)]],
  });

  constructor() {
    this.load();
  }

  protected showError(name: keyof typeof this.form.controls): boolean {
    const control = this.form.controls[name];

    return control.invalid && control.touched;
  }

  /** Shows the digits in groups of 4, keeping the cursor after the digit it was after. */
  protected formatCardNumber(input: HTMLInputElement): void {
    const cursor = input.selectionStart ?? input.value.length;
    const digitsBefore = onlyDigits(input.value.slice(0, cursor)).length;
    const formatted = onlyDigits(input.value)
      .slice(0, CARD_DIGITS)
      .replace(/(\d{4})(?=\d)/g, '$1 ');

    input.value = formatted;
    this.form.controls.cardNumber.setValue(formatted);

    const position = digitsBefore + Math.floor(Math.max(digitsBefore - 1, 0) / 4);
    input.setSelectionRange(position, position);
  }

  /** Puts the slash of MM/YY in by itself. */
  protected formatExpiry(input: HTMLInputElement): void {
    const digits = onlyDigits(input.value).slice(0, 4);
    const formatted = digits.length > 2 ? `${digits.slice(0, 2)}/${digits.slice(2)}` : digits;

    input.value = formatted;
    this.form.controls.expiry.setValue(formatted);
  }

  protected pay(): void {
    this.form.markAllAsTouched();

    if (this.form.invalid || this.paying()) {
      return;
    }

    const { holderName, cardNumber, expiry, cvc, email } = this.form.getRawValue();
    const [month, year] = expiry.split('/');
    const trimmedEmail = email.trim();

    this.paying.set(true);
    this.errorMessage.set('');

    this.announcementService
      .boost(this.announcementId, {
        cardNumber: onlyDigits(cardNumber),
        holderName: holderName.trim(),
        expMonth: Number(month),
        expYear: 2000 + Number(year),
        cvc,
        email: trimmedEmail || null,
      })
      .subscribe({
        next: ({ boostedUntil }) => {
          this.paying.set(false);
          this.boostedUntil.set(boostedUntil);
          this.confirmationEmail.set(trimmedEmail);
          // the card details are not needed any more
          this.form.reset();
          this.state.set('paid');
        },
        error: (error: unknown) => {
          this.paying.set(false);
          this.errorMessage.set(
            backendErrorMessage(error, 'Could not make the payment. Please try again.'),
          );
        },
      });
  }

  private load(): void {
    if (!Number.isInteger(this.announcementId) || this.announcementId <= 0) {
      this.unavailable('Announcement not found.');
      return;
    }

    this.announcementService.getById(this.announcementId).subscribe({
      next: (announcement) => {
        if (announcement.ownerId !== this.authService.user()?.id) {
          this.unavailable('You can only boost your own announcements.');
        } else if (announcement.status !== 'ACTIVE') {
          this.unavailable('Only active announcements can be boosted.');
        } else {
          this.announcement.set(announcement);
          this.state.set('form');
        }
      },
      error: (error: unknown) => {
        this.unavailable(
          error instanceof HttpErrorResponse && error.status === 404
            ? 'Announcement not found.'
            : 'Could not load the announcement. Please try again later.',
        );
      },
    });
  }

  private unavailable(message: string): void {
    this.unavailableMessage.set(message);
    this.state.set('unavailable');
  }
}

function onlyDigits(value: string): string {
  return value.replace(/\D/g, '');
}

/** 16 digits; the spaces of the groups do not count. */
function cardNumberValidator({ value }: AbstractControl<string>): ValidationErrors | null {
  return !value || onlyDigits(value).length === CARD_DIGITS ? null : { cardNumber: true };
}

/** The email is optional, but what is typed has to look like an address. */
function emailValidator({ value }: AbstractControl<string>): ValidationErrors | null {
  const email = value?.trim();

  return !email || /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email) ? null : { email: true };
}
