import { HttpErrorResponse } from '@angular/common/http';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { Observable, of, Subject, throwError } from 'rxjs';
import { Mock } from 'vitest';

import { TagOrderRequest, TagOrderResponse } from '../../models/tag.model';
import { AuthService } from '../../services/auth.service';
import { TagOrderService } from '../../services/tag-order.service';
import { TagCheckout } from './tag-checkout';

@Component({ template: '' })
class Empty {}

describe('TagCheckout', () => {
  const url = '/tag/checkout?name=Mira&shape=HEART&color=GOLD&quantity=2';

  const response: TagOrderResponse = {
    orderNumber: 'SP-2026-0001',
    petName: 'Mira',
    shape: 'HEART',
    color: 'GOLD',
    quantity: 2,
    unitPrice: 42,
    subtotal: 84,
    shipping: 15,
    codFee: 0,
    total: 99,
    paymentMethod: 'CARD',
    estimatedDelivery: '3–5 working days',
  };

  let placeOrder: Mock<(request: TagOrderRequest) => Observable<TagOrderResponse>>;
  let harness: RouterTestingHarness;
  let element: HTMLElement;

  async function open(address = url): Promise<void> {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([
          { path: 'tag/checkout', component: TagCheckout },
          { path: 'tag', component: Empty },
          { path: 'announcements', component: Empty },
        ]),
        { provide: TagOrderService, useValue: { placeOrder } },
        { provide: AuthService, useValue: { user: () => ({ id: 1, displayName: 'Ana Pop' }) } },
      ],
    });
    harness = await RouterTestingHarness.create();
    await harness.navigateByUrl(address);
    await harness.fixture.whenStable();
    element = harness.routeNativeElement!;
  }

  async function stable(): Promise<void> {
    harness.fixture.detectChanges();
    await harness.fixture.whenStable();
  }

  function type(id: string, value: string): void {
    const input = element.querySelector<HTMLInputElement>(`#${id}`)!;
    input.value = value;
    input.dispatchEvent(new Event('input'));
  }

  function choose(id: string, value: string): void {
    const select = element.querySelector<HTMLSelectElement>(`#${id}`)!;
    select.value = value;
    select.dispatchEvent(new Event('change'));
  }

  async function fillDelivery(email = ''): Promise<void> {
    type('fullName', 'Ana Pop');
    type('email', email);
    type('phone', '0712345678');
    type('address', 'Str. Florilor 12');
    type('city', 'Cluj-Napoca');
    choose('county', 'Cluj');
    type('postalCode', '400000');
    await stable();
  }

  async function fillCard(): Promise<void> {
    type('holderName', 'Ana Pop');
    type('cardNumber', '4242424242424242');
    type('expiry', '1230');
    type('cvc', '123');
    await stable();
  }

  async function payCash(): Promise<void> {
    element.querySelector<HTMLInputElement>('#pay-cash')!.click();
    await stable();
  }

  async function submit(): Promise<void> {
    element.querySelector<HTMLButtonElement>('.place')!.click();
    await stable();
  }

  const summary = () =>
    [...element.querySelectorAll('.summary dt')].map((term) => [
      term.textContent?.trim(),
      term.nextElementSibling?.textContent?.trim(),
    ]);

  beforeEach(() => {
    placeOrder = vi.fn((_request: TagOrderRequest) => of(response));
  });

  it.each([
    ['no choices', '/tag/checkout'],
    ['a wrong shape', '/tag/checkout?name=Mira&shape=STAR&color=GOLD&quantity=2'],
  ])('should send the user back to /tag with %s', async (_case, address) => {
    await open(address);

    expect(TestBed.inject(Router).url).toBe('/tag');
  });

  it('should fill in the full name and the name on the card with the name of the user', async () => {
    await open();

    expect(element.querySelector<HTMLInputElement>('#fullName')?.value).toBe('Ana Pop');
    expect(element.querySelector<HTMLInputElement>('#holderName')?.value).toBe('Ana Pop');
  });

  it('should sum up the order with the shipping', async () => {
    await open();

    expect(summary()).toEqual([
      ['Price per tag', '42 lei'],
      ['Quantity', '2'],
      ['Subtotal', '84 lei'],
      ['Shipping', '15 lei'],
      ['Total', '99 lei'],
    ]);
    expect(element.querySelector('.place')?.textContent?.trim()).toBe('Place order · 99 lei');
  });

  it('should add the fee and hide the card fields for cash on delivery', async () => {
    await open();

    await payCash();

    expect(summary()).toContainEqual(['Cash on delivery fee', '5 lei']);
    expect(summary()).toContainEqual(['Total', '104 lei']);
    expect(element.querySelector('#cardNumber')).toBeNull();
    expect(element.querySelector('.demo')).toBeNull();
  });

  it('should link back to the tag page with the same choices', async () => {
    await open();

    expect(element.querySelector('.change')?.getAttribute('href')).toBe(
      '/tag?name=Mira&shape=HEART&color=GOLD&quantity=2',
    );
  });

  it('should not send an incomplete order', async () => {
    await open();

    await submit();

    expect(placeOrder).not.toHaveBeenCalled();
    expect(element.querySelectorAll('.field-error').length).toBeGreaterThan(0);
  });

  it('should explain a wrong phone number and postal code', async () => {
    await open();
    type('phone', '123');
    type('postalCode', '40');

    await submit();

    const errors = [...element.querySelectorAll('.field-error')].map((e) => e.textContent?.trim());
    expect(errors).toContain('Enter a mobile number like 0712345678.');
    expect(errors).toContain('The postal code has 6 digits.');
  });

  it('should send a card order with the card digits only and no email', async () => {
    await open();
    await fillDelivery();
    await fillCard();

    await submit();

    expect(placeOrder).toHaveBeenCalledWith({
      petName: 'Mira',
      shape: 'HEART',
      color: 'GOLD',
      quantity: 2,
      fullName: 'Ana Pop',
      email: null,
      phone: '0712345678',
      address: 'Str. Florilor 12',
      city: 'Cluj-Napoca',
      county: 'Cluj',
      postalCode: '400000',
      paymentMethod: 'CARD',
      card: {
        cardNumber: '4242424242424242',
        holderName: 'Ana Pop',
        expMonth: 12,
        expYear: 2030,
        cvc: '123',
      },
    });
  });

  it('should send a cash order without a card', async () => {
    placeOrder.mockReturnValue(
      of({ ...response, paymentMethod: 'CASH_ON_DELIVERY', codFee: 5, total: 104 }),
    );
    await open();
    await fillDelivery('ana@safepaws.dev');
    await payCash();

    await submit();

    const request = placeOrder.mock.calls[0][0];
    expect(request.paymentMethod).toBe('CASH_ON_DELIVERY');
    expect(request.card).toBeNull();
    expect(request.email).toBe('ana@safepaws.dev');
  });

  it('should confirm the order and say where the email went', async () => {
    placeOrder.mockReturnValue(
      of({ ...response, paymentMethod: 'CASH_ON_DELIVERY', codFee: 5, total: 104 }),
    );
    await open();
    await fillDelivery('ana@safepaws.dev');
    await payCash();

    await submit();

    expect(element.querySelector('h1')?.textContent?.trim()).toBe('Order SP-2026-0001 placed');
    expect(element.querySelector('.total')?.textContent?.trim()).toBe('Total: 104 lei');
    expect(element.querySelector('.payment')?.textContent?.trim()).toBe(
      'Cash on delivery: please have 104 lei ready for the courier.',
    );
    expect(element.querySelector('.sent')?.textContent?.trim()).toBe(
      'A confirmation was sent to ana@safepaws.dev.',
    );
    expect(element.querySelector('form')).toBeNull();
  });

  it('should not mention an email when none was typed', async () => {
    await open();
    await fillDelivery();
    await fillCard();

    await submit();

    expect(element.querySelector('.payment')?.textContent?.trim()).toBe('Paid by card.');
    expect(element.querySelector('.sent')).toBeNull();
  });

  it('should show what the backend says went wrong, with a full stop', async () => {
    placeOrder.mockReturnValue(
      throwError(
        () => new HttpErrorResponse({ status: 402, error: { message: 'Insufficient funds' } }),
      ),
    );
    await open();
    await fillDelivery();
    await fillCard();

    await submit();

    expect(element.querySelector('.error-message')?.textContent?.trim()).toBe(
      'Insufficient funds.',
    );
    expect(element.querySelector('form')).not.toBeNull();
  });

  it('should disable the button while the order is being placed', async () => {
    placeOrder.mockReturnValue(new Subject<TagOrderResponse>());
    await open();
    await fillDelivery();
    await fillCard();

    await submit();

    expect(element.querySelector<HTMLButtonElement>('.place')!.disabled).toBe(true);
  });
});
