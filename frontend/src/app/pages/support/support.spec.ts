import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { Support } from './support';

describe('Support', () => {
  let fixture: ComponentFixture<Support>;
  let element: HTMLElement;

  beforeEach(async () => {
    TestBed.configureTestingModule({ providers: [provideRouter([])] });
    fixture = TestBed.createComponent(Support);
    await fixture.whenStable();
    element = fixture.nativeElement as HTMLElement;
  });

  const amountButtons = () => [...element.querySelectorAll<HTMLButtonElement>('.amount')];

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

  it('should not thank anyone before a click', () => {
    expect(element.querySelector('.thanks')).toBeNull();
  });

  it('should thank the user and mark the chosen amount after a click', async () => {
    amountButtons()[1].click();
    await fixture.whenStable();

    expect(element.querySelector('.thanks')?.textContent?.trim()).toBe(
      'Thank you! This is a demo.',
    );
    expect(amountButtons().map((button) => button.getAttribute('aria-pressed'))).toEqual([
      'false',
      'true',
      'false',
    ]);
  });

  it('should link to the SafePaws Tag', () => {
    expect(element.querySelector('.tag-card')?.getAttribute('href')).toBe('/tag');
  });
});
