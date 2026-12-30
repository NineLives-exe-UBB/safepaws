import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { AuthService } from '../../services/auth.service';
import { Support } from './support';

describe('Support', () => {
  let fixture: ComponentFixture<Support>;
  let element: HTMLElement;

  let displayName: string | null;

  async function render(): Promise<void> {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        {
          provide: AuthService,
          useValue: { user: () => (displayName ? { id: 1, displayName } : null) },
        },
      ],
    });
    fixture = TestBed.createComponent(Support);
    await fixture.whenStable();
    element = fixture.nativeElement as HTMLElement;
  }

  beforeEach(async () => {
    displayName = 'Ana Pop';
    await render();
  });

  const amountButtons = () => [...element.querySelectorAll<HTMLButtonElement>('.amount')];
  const input = (id: string) => element.querySelector<HTMLInputElement>(`#${id}`)!;

  async function choose(index: number): Promise<void> {
    amountButtons()[index].click();
    await fixture.whenStable();
  }

  async function type(id: string, value: string): Promise<void> {
    input(id).value = value;
    input(id).dispatchEvent(new Event('input'));
    await fixture.whenStable();
  }

  async function donate(): Promise<void> {
    element.querySelector<HTMLButtonElement>('form .button')!.click();
    await fixture.whenStable();
  }

  it('should say where the money would go', () => {
    expect([...element.querySelectorAll('.costs h3')].map((h) => h.textContent?.trim())).toEqual([
      'Servers',
      'Posters',
      'Shelters',
    ]);
  });

  it('should offer 10, 25 and 50 lei', () => {
    expect(amountButtons().map((button) => button.textContent?.trim())).toEqual([
      '10 lei',
      '25 lei',
      '50 lei',
    ]);
  });

  it('should show no card form and no thanks before an amount is chosen', () => {
    expect(element.querySelector('form')).toBeNull();
    expect(element.querySelector('.thanks')).toBeNull();
  });

  it('should show the card form for the chosen amount, with the name of the user', async () => {
    await choose(1);

    expect(amountButtons().map((button) => button.getAttribute('aria-pressed'))).toEqual([
      'false',
      'true',
      'false',
    ]);
    expect(input('holderName').value).toBe('Ana Pop');
    expect(element.querySelector('form .button')?.textContent?.trim()).toBe('Donate 25 lei');
  });

  it('should leave the name empty for a guest', async () => {
    TestBed.resetTestingModule();
    displayName = null;
    await render();

    await choose(0);

    expect(input('holderName').value).toBe('');
  });

  it('should not thank anyone while the card is incomplete', async () => {
    await choose(0);

    await donate();

    expect(element.querySelector('.thanks')).toBeNull();
    expect([...element.querySelectorAll('.field-error')].map((e) => e.textContent?.trim())).toEqual(
      ['Enter the card number.', 'Enter the expiry date.', 'Enter the CVC.'],
    );
  });

  it('should thank the user for the amount once the card is filled in', async () => {
    await choose(2);
    await type('cardNumber', '4242424242424242');
    await type('expiry', '1230');
    await type('cvc', '123');

    await donate();

    expect(element.querySelector('form')).toBeNull();
    expect(element.querySelector('.thanks')?.textContent?.trim()).toBe(
      'Thank you for your donation of 50 lei! This is a demo, so no money was taken.',
    );
  });

  it('should link to the SafePaws Tag', () => {
    expect(element.querySelector('.tag-card')?.getAttribute('href')).toBe('/tag');
  });
});
