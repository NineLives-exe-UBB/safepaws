import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';

import { AuthService } from '../../services/auth.service';
import { CARD_VALIDATORS, formatCardNumberInput, formatExpiryInput } from '../../shared/card-form';

interface Cost {
  title: string;
  description: string;
}

/**
 * A donation page for the demo: the card form only checks what is typed. Nothing is sent to the
 * backend, and no money is taken, not even from a demo card.
 */
@Component({
  selector: 'app-support',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './support.html',
  styleUrl: './support.css',
})
export class Support {
  private readonly authService = inject(AuthService);
  private readonly fb = inject(FormBuilder);

  protected readonly amounts = [10, 25, 50];

  protected readonly costs: Cost[] = [
    {
      title: 'Servers',
      description: 'Keeping SafePaws online, fast and free for every owner and neighbour.',
    },
    {
      title: 'Posters',
      description: 'Printing posters with QR codes for owners who cannot print them at home.',
    },
    {
      title: 'Shelters',
      description: 'Helping partner shelters care for found pets until their owners come.',
    },
  ];

  /** The amount that was clicked; null until then. */
  protected readonly chosenAmount = signal<number | null>(null);

  /** The amount of the donation just made; null while the form is shown. */
  protected readonly donatedAmount = signal<number | null>(null);

  protected readonly form = this.fb.nonNullable.group({
    // a logged-in user most likely pays with their own card; a guest types the name
    holderName: [this.authService.user()?.displayName ?? '', CARD_VALIDATORS.holderName],
    cardNumber: ['', CARD_VALIDATORS.cardNumber],
    expiry: ['', CARD_VALIDATORS.expiry],
    cvc: ['', CARD_VALIDATORS.cvc],
  });

  protected chooseAmount(amount: number): void {
    this.chosenAmount.set(amount);
    this.donatedAmount.set(null);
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

  protected donate(): void {
    this.form.markAllAsTouched();

    if (this.form.invalid || this.chosenAmount() === null) {
      return;
    }

    this.donatedAmount.set(this.chosenAmount());
    this.chosenAmount.set(null);
    this.form.reset();
  }
}
