import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, ValidatorFn, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';

import { TagPreview } from '../../components/tag-preview/tag-preview';
import {
  COD_FEE,
  COLOR_LABELS,
  COUNTIES,
  tagChoicesFromQueryParams,
  orderTotals,
  SHAPE_LABELS,
  TagChoices,
  TagOrderRequest,
  TagOrderResponse,
  tagChoicesToQueryParams,
} from '../../models/tag.model';
import { PaymentMethod } from '../../models/payment.model';
import { TagOrderService } from '../../services/tag-order.service';
import {
  cardNumberValidator,
  emailValidator,
  EXPIRY_PATTERN,
  formatCardNumberInput,
  formatExpiryInput,
  onlyDigits,
} from '../../shared/card-form';
import { backendErrorMessage } from '../../shared/messages';

type CardField = 'holderName' | 'cardNumber' | 'expiry' | 'cvc';

/** Checked only when the user pays by card. */
const CARD_VALIDATORS: Record<CardField, ValidatorFn[]> = {
  holderName: [Validators.required, Validators.pattern(/\S/)],
  cardNumber: [Validators.required, cardNumberValidator],
  expiry: [Validators.required, Validators.pattern(EXPIRY_PATTERN)],
  cvc: [Validators.required, Validators.pattern(/^\d{3}$/)],
};

/** The order of a SafePaws Tag: delivery, payment (demo card or cash on delivery) and summary. */
@Component({
  selector: 'app-tag-checkout',
  imports: [ReactiveFormsModule, RouterLink, TagPreview],
  templateUrl: './tag-checkout.html',
  styleUrl: './tag-checkout.css',
})
export class TagCheckout {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly tagOrderService = inject(TagOrderService);
  private readonly fb = inject(FormBuilder);

  protected readonly counties = COUNTIES;
  protected readonly shapeLabels = SHAPE_LABELS;
  protected readonly colorLabels = COLOR_LABELS;
  protected readonly codFee = COD_FEE;

  /** The tag chosen on the /tag page, from the URL; null when the link is wrong. */
  protected readonly choices: TagChoices | null = tagChoicesFromQueryParams((name) =>
    this.route.snapshot.queryParamMap.get(name),
  );
  protected readonly queryParams = this.choices ? tagChoicesToQueryParams(this.choices) : {};

  protected readonly placing = signal(false);
  protected readonly errorMessage = signal('');
  protected readonly order = signal<TagOrderResponse | null>(null);
  /** Where the confirmation went; empty when no email was typed. */
  protected readonly confirmationEmail = signal('');

  protected readonly form = this.fb.nonNullable.group({
    fullName: ['', [Validators.required, Validators.pattern(/\S/)]],
    email: ['', emailValidator],
    phone: ['', [Validators.required, Validators.pattern(/^07\d{8}$/)]],
    address: ['', [Validators.required, Validators.pattern(/\S/)]],
    city: ['', [Validators.required, Validators.pattern(/\S/)]],
    county: ['', Validators.required],
    postalCode: ['', [Validators.required, Validators.pattern(/^\d{6}$/)]],
    paymentMethod: ['CARD' as PaymentMethod],
    holderName: [''],
    cardNumber: [''],
    expiry: [''],
    cvc: [''],
  });

  protected readonly paymentMethod = toSignal(this.form.controls.paymentMethod.valueChanges, {
    initialValue: this.form.controls.paymentMethod.value,
  });

  /** Only to show; the backend calculates the prices again and its answer is the one confirmed. */
  protected readonly totals = computed(() =>
    this.choices ? orderTotals(this.choices, this.paymentMethod()) : null,
  );

  constructor() {
    if (!this.choices) {
      // a wrong or old link: the user chooses the tag again
      this.router.navigate(['/tag']);
    }

    this.applyCardValidators(this.form.controls.paymentMethod.value);
    this.form.controls.paymentMethod.valueChanges
      .pipe(takeUntilDestroyed())
      .subscribe((method) => this.applyCardValidators(method));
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

  protected placeOrder(): void {
    this.form.markAllAsTouched();

    if (!this.choices || this.form.invalid || this.placing()) {
      return;
    }

    const value = this.form.getRawValue();
    const [month, year] = value.expiry.split('/');
    const email = value.email.trim();

    const request: TagOrderRequest = {
      petName: this.choices.petName,
      shape: this.choices.shape,
      color: this.choices.color,
      quantity: this.choices.quantity,
      fullName: value.fullName.trim(),
      email: email || null,
      phone: value.phone.trim(),
      address: value.address.trim(),
      city: value.city.trim(),
      county: value.county,
      postalCode: value.postalCode.trim(),
      paymentMethod: value.paymentMethod,
      card:
        value.paymentMethod === 'CARD'
          ? {
              cardNumber: onlyDigits(value.cardNumber),
              holderName: value.holderName.trim(),
              expMonth: Number(month),
              expYear: 2000 + Number(year),
              cvc: value.cvc,
            }
          : null,
    };

    this.placing.set(true);
    this.errorMessage.set('');

    this.tagOrderService.placeOrder(request).subscribe({
      next: (order) => {
        this.placing.set(false);
        this.confirmationEmail.set(email);
        // the card and the address are not needed any more
        this.form.reset();
        this.order.set(order);
      },
      error: (error: unknown) => {
        this.placing.set(false);
        this.errorMessage.set(
          backendErrorMessage(error, 'Could not place the order. Please try again.'),
        );
      },
    });
  }

  private applyCardValidators(method: PaymentMethod): void {
    (Object.keys(CARD_VALIDATORS) as CardField[]).forEach((name) => {
      const control = this.form.controls[name];

      control.setValidators(method === 'CARD' ? CARD_VALIDATORS[name] : null);
      control.updateValueAndValidity({ emitEvent: false });
    });
  }
}
