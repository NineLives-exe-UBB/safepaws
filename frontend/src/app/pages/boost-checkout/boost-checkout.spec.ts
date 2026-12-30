import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';

import { environment } from '../../../environments/environment';
import { Announcement } from '../../models/announcement.model';
import { AuthService } from '../../services/auth.service';
import { BoostCheckout } from './boost-checkout';
import { testAnnouncement } from '../../testing/fixtures';

describe('BoostCheckout', () => {
  const announcement = testAnnouncement({ photos: [{ id: 2, url: '/photos/2', isMain: true }] });
  const announcementUrl = `${environment.apiUrl}/announcements/9`;
  const boostUrl = `${environment.apiUrl}/announcements/9/boost`;

  const currentUser = signal({ id: 5, email: 'ana@safepaws.dev', displayName: 'Ana Pop' });

  let fixture: ComponentFixture<BoostCheckout>;
  let element: HTMLElement;
  let http: HttpTestingController;

  const find = <T extends HTMLElement = HTMLElement>(selector: string) =>
    element.querySelector<T>(selector);
  const text = (selector: string) => find(selector)?.textContent?.replace(/\s+/g, ' ').trim();
  const field = (id: string) => find<HTMLInputElement>(`#${id}`)!;
  const payButton = () => find<HTMLButtonElement>('form button')!;
  const errors = () =>
    [...element.querySelectorAll('.field-error')].map((error) => error.textContent?.trim());

  async function create(id = '9'): Promise<void> {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: { user: currentUser } },
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: convertToParamMap({ id }) } },
        },
      ],
    });
    fixture = TestBed.createComponent(BoostCheckout);
    http = TestBed.inject(HttpTestingController);
    await fixture.whenStable();
    element = fixture.nativeElement as HTMLElement;
  }

  async function render(value: Announcement = announcement): Promise<void> {
    await create();
    http.expectOne(announcementUrl).flush(value);
    await fixture.whenStable();
  }

  async function type(id: string, value: string): Promise<void> {
    field(id).value = value;
    field(id).dispatchEvent(new Event('input'));
    await fixture.whenStable();
  }

  async function fill(values: Partial<Record<string, string>> = {}): Promise<void> {
    const all = {
      holderName: '  SafePaws Demo  ',
      cardNumber: '4242424242424242',
      expiry: '1230',
      cvc: '123',
      email: '',
      ...values,
    };

    for (const [id, value] of Object.entries(all)) {
      await type(id, value!);
    }
  }

  async function submit(): Promise<void> {
    payButton().click();
    await fixture.whenStable();
  }

  async function answer(body: object, status = 200): Promise<void> {
    http.expectOne(boostUrl).flush(body, { status, statusText: 'Answer' });
    await fixture.whenStable();
  }

  beforeEach(() => currentUser.set({ id: 5, email: 'ana@safepaws.dev', displayName: 'Ana Pop' }));

  afterEach(() => http.verify());

  describe('the page', () => {
    it('should show the summary before the form', async () => {
      await render();

      expect(find('.summary img')?.getAttribute('src')).toBe(`${environment.apiUrl}/photos/2`);
      expect(text('.summary h2')).toBe('Misi');
      expect(text('.offer')).toBe('7 days at the top of the list');
      expect(text('.price')).toBe('9.99 lei');
      expect(find('.checkout')?.firstElementChild?.classList).toContain('summary');
      expect(text('form button')).toBe('Pay 9.99 lei');
    });

    it('should use the species and say "No photo" when there is no name or photo', async () => {
      await render({ ...announcement, petName: null, photos: [] });

      expect(text('.summary h2')).toBe('Cat');
      expect(text('.summary .photo')).toBe('No photo');
    });

    it('should list the four test cards and what each does, above the form', async () => {
      await render();
      const cards = [...element.querySelectorAll('.demo li')].map((item) =>
        item.textContent?.replace(/\s+/g, ' ').trim(),
      );

      expect(text('.demo h2')).toBe('Demo mode — no real payment');
      expect(cards).toEqual([
        '4242 4242 4242 4242, 12/30: the payment goes through.',
        '4000 0000 0000 0002, 12/30: the card is declined.',
        '4000 0000 0000 9995, 12/30: not enough funds.',
        '4000 0000 0000 0069, 12/25: the card has expired.',
      ]);
      expect(find('.payment')?.firstElementChild?.classList).toContain('demo');
    });

    it('should fill in the name on the card with the name of the user', async () => {
      await render();

      expect(find<HTMLInputElement>('#holderName')?.value).toBe('Ana Pop');
    });

    it('should label the email as only for the confirmation', async () => {
      await render();

      expect(text('label[for="email"]')).toBe(
        'Email (optional, for receiving a confirmation only)',
      );
    });

    it.each([
      ['another user', { ownerId: 8 }, 'You can only boost your own announcements.'],
      ['a resolved one', { status: 'RESOLVED' }, 'Only active announcements can be boosted.'],
      [
        'one that is already boosted',
        { boostedUntil: '2099-01-01T10:00:00' },
        'This announcement is already boosted.',
      ],
    ] as const)('should not show the form for %s', async (_name, change, message) => {
      await render({ ...announcement, ...change });

      expect(find('form')).toBeNull();
      expect(text('.error-message')).toBe(message);
    });

    it.each([
      [404, 'Announcement not found.'],
      [500, 'Could not load the announcement. Please try again later.'],
    ])('should explain a %i when loading', async (status, message) => {
      await create();
      http.expectOne(announcementUrl).flush({}, { status, statusText: 'Error' });
      await fixture.whenStable();

      expect(text('.error-message')).toBe(message);
    });

    it('should not ask the backend for an id that is not a number', async () => {
      await create('abc');

      expect(text('.error-message')).toBe('Announcement not found.');
    });
  });

  describe('typing', () => {
    it('should show the card number in groups of 4 digits and keep only 16', async () => {
      await render();

      await type('cardNumber', '4242-4242 4242x4242999');

      expect(field('cardNumber').value).toBe('4242 4242 4242 4242');
    });

    it('should keep the cursor where the user is typing', async () => {
      await render();
      const input = field('cardNumber');
      input.value = '42429 4242';
      input.setSelectionRange(5, 5);

      input.dispatchEvent(new Event('input'));

      expect(input.value).toBe('4242 9424 2');
      expect(input.selectionStart).toBe(6);
    });

    it('should put the slash into the expiry date', async () => {
      await render();

      await type('expiry', '12');
      expect(field('expiry').value).toBe('12');

      await type('expiry', '1230');
      expect(field('expiry').value).toBe('12/30');
    });
  });

  describe('validation', () => {
    it('should require the card fields, but not the email, and send nothing', async () => {
      await render();

      await submit();

      // the name on the card is already filled in with the name of the user
      expect(errors()).toEqual([
        'Enter the card number.',
        'Enter the expiry date.',
        'Enter the CVC.',
      ]);
      http.expectNone(boostUrl);
    });

    it.each([
      ['holderName', '   ', 'Enter the name on the card.'],
      ['cardNumber', '424242424242424', 'The card number must have 16 digits.'],
      ['expiry', '1330', 'Enter a month from 01 to 12 and a year, as MM/YY.'],
      ['expiry', '0030', 'Enter a month from 01 to 12 and a year, as MM/YY.'],
      ['expiry', '123', 'Enter a month from 01 to 12 and a year, as MM/YY.'],
      ['cvc', '12', 'The CVC must have 3 digits.'],
      ['cvc', '12a', 'The CVC must have 3 digits.'],
      ['email', 'ana@', 'Enter a valid email address.'],
      ['email', 'ana@safepaws', 'Enter a valid email address.'],
    ])('should reject %s "%s"', async (id, value, message) => {
      await render();
      await fill({ [id]: value });

      await submit();

      expect(errors()).toEqual([message]);
      http.expectNone(boostUrl);
    });
  });

  describe('paying', () => {
    it('should send digits only, and null for an empty email', async () => {
      await render();
      await fill({ email: '   ' });

      await submit();
      const request = http.expectOne(boostUrl);

      expect(request.request.method).toBe('POST');
      expect(request.request.body).toEqual({
        card: {
          cardNumber: '4242424242424242',
          holderName: 'SafePaws Demo',
          expMonth: 12,
          expYear: 2030,
          cvc: '123',
        },
        email: null,
      });
      request.flush({ boostedUntil: '2026-12-19T18:00:00' });
    });

    it('should disable the button and send only once while waiting', async () => {
      await render();
      await fill();

      await submit();
      expect(payButton().disabled).toBe(true);
      find<HTMLFormElement>('form')!.dispatchEvent(new Event('submit'));

      await answer({ boostedUntil: '2026-12-19T18:00:00' });
    });

    it('should confirm without mentioning an email when none was typed', async () => {
      await render();
      await fill();
      await submit();

      await answer({ boostedUntil: '2026-12-19T18:00:00' });

      expect(text('.until')).toBe('Boosted until 19 Dec 2026, 18:00.');
      expect(find('.sent')).toBeNull();
      expect(find('form')).toBeNull();
      expect(text('.confirmation .button')).toBe('Back to announcement');
      expect(find('.confirmation .button')?.getAttribute('href')).toBe('/announcements/9');
    });

    it('should say where the confirmation went when an email was typed', async () => {
      await render();
      await fill({ email: ' ana@safepaws.dev ' });
      await submit();
      const request = http.expectOne(boostUrl);

      expect(request.request.body.email).toBe('ana@safepaws.dev');
      request.flush({ boostedUntil: '2026-12-19T18:00:00' });
      await fixture.whenStable();

      expect(text('.sent')).toBe('A confirmation was sent to ana@safepaws.dev.');
    });

    it.each([
      [400, 'Invalid card number or CVC', 'Invalid card number or CVC.'],
      [400, 'The card has expired', 'The card has expired.'],
      [402, 'The card was declined', 'The card was declined.'],
      [402, 'Insufficient funds', 'Insufficient funds.'],
    ])('should show the %i "%s" under the form', async (status, message, shown) => {
      await render();
      await fill();
      await submit();

      await answer({ message }, status);

      expect(text('.error-message')).toBe(shown);
      expect(payButton().disabled).toBe(false);
      expect(field('cardNumber').value).toBe('4242 4242 4242 4242');
    });

    it('should show the field errors of the backend', async () => {
      await render();
      await fill();
      await submit();

      await answer(
        {
          message: 'Some fields are invalid',
          fieldErrors: [{ field: 'cvc', message: 'CVC must have 3 digits' }],
        },
        400,
      );

      expect(text('.error-message')).toBe('CVC must have 3 digits.');
    });

    it('should explain a failure without a message, and let the user try again', async () => {
      await render();
      await fill();
      await submit();
      await answer({}, 500);
      expect(text('.error-message')).toBe('Could not make the payment. Please try again.');

      await submit();
      expect(find('.error-message')).toBeNull();
      await answer({ boostedUntil: '2026-12-19T18:00:00' });
    });
  });
});
