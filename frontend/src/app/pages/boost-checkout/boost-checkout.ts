import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';

import { DemoCards } from '../../components/demo-cards/demo-cards';
import { Announcement, SPECIES_LABELS } from '../../models/announcement.model';
import { BOOST_DAYS, BOOST_PRICE_LEI, isBoosted } from '../../models/boost.model';
import { AnnouncementService } from '../../services/announcement.service';
import { AuthService } from '../../services/auth.service';
import {
  CARD_VALIDATORS,
  formatCardNumberInput,
  formatExpiryInput,
  toCardDetails,
} from '../../shared/card-form';
import { emailValidator } from '../../shared/account-rules';
import { DATE_FORMAT } from '../../shared/date-format';
import { backendErrorMessage } from '../../shared/messages';
import { routeId } from '../../shared/route-id';

type PageState = 'loading' | 'form' | 'paid' | 'unavailable';

const MAX_EMAIL_LENGTH = 255;

/** Paying for a boost of an announcement with a demo card. Only for the owner of an active announcement. */
@Component({
  selector: 'app-boost-checkout',
  imports: [DatePipe, DemoCards, ReactiveFormsModule, RouterLink],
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

  protected readonly announcementId = routeId(inject(ActivatedRoute));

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
    // the owner pays for their own announcement, so their name is the likely one; it can be changed
    holderName: [this.authService.user()?.displayName ?? '', CARD_VALIDATORS.holderName],
    cardNumber: ['', CARD_VALIDATORS.cardNumber],
    expiry: ['', CARD_VALIDATORS.expiry],
    cvc: ['', CARD_VALIDATORS.cvc],
    email: ['', [emailValidator, Validators.maxLength(MAX_EMAIL_LENGTH)]],
  });

  constructor() {
    this.load();
  }

  protected showError(name: keyof typeof this.form.controls): boolean {
    const control = this.form.controls[name];

    return control.invalid && control.touched;
  }

  protected formatCardNumber(input: HTMLInputElement): void {
    this.form.controls.cardNumber.setValue(formatCardNumberInput(input));
  }

  protected formatExpiry(input: HTMLInputElement): void {
    this.form.controls.expiry.setValue(formatExpiryInput(input));
  }

  protected pay(): void {
    this.form.markAllAsTouched();

    if (this.form.invalid || this.paying() || this.announcementId === undefined) {
      return;
    }

    const { email, ...card } = this.form.getRawValue();
    const trimmedEmail = email.trim();

    this.paying.set(true);
    this.errorMessage.set('');

    this.announcementService
      .boost(this.announcementId, { card: toCardDetails(card), email: trimmedEmail || null })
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
    if (this.announcementId === undefined) {
      this.unavailable('Announcement not found.');
      return;
    }

    this.announcementService.getById(this.announcementId).subscribe({
      next: (announcement) => {
        if (announcement.ownerId !== this.authService.user()?.id) {
          this.unavailable('You can only boost your own announcements.');
        } else if (announcement.status !== 'ACTIVE') {
          this.unavailable('Only active announcements can be boosted.');
        } else if (isBoosted(announcement.boostedUntil, announcement.status)) {
          this.unavailable('This announcement is already boosted.');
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
