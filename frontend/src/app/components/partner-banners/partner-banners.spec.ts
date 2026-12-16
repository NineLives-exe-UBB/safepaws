import { ComponentFixture, TestBed } from '@angular/core/testing';

import { PartnerBanners, ROTATION_MS } from './partner-banners';

describe('PartnerBanners', () => {
  let fixture: ComponentFixture<PartnerBanners>;
  let element: HTMLElement;

  beforeEach(async () => {
    vi.useFakeTimers();
    fixture = TestBed.createComponent(PartnerBanners);
    fixture.detectChanges();
    element = fixture.nativeElement as HTMLElement;
  });

  afterEach(() => {
    fixture.destroy();
    vi.useRealTimers();
  });

  const shownNames = () =>
    [...element.querySelectorAll('.banner.shown img')].map((image) => image.getAttribute('alt'));

  it('should have two partners on each side, each labeled as a partner', () => {
    expect(element.querySelectorAll('.left .banner')).toHaveLength(2);
    expect(element.querySelectorAll('.right .banner')).toHaveLength(2);
    expect(
      [...element.querySelectorAll('figcaption')].map((label) => label.textContent?.trim()),
    ).toEqual(['Partner', 'Partner', 'Partner', 'Partner']);
  });

  it('should name every partner and take the images from /partners', () => {
    const images = [...element.querySelectorAll('img')];

    expect(images.map((image) => image.getAttribute('alt'))).toEqual([
      'PawCare Vet Clinic',
      'Happy Tails Pet Shop',
      'Second Chance Animal Shelter',
      'Whiskers & Woof Grooming',
    ]);
    expect(images.every((image) => image.getAttribute('src')?.startsWith('partners/'))).toBe(true);
  });

  it('should show one banner on each side at first', () => {
    expect(shownNames()).toEqual(['PawCare Vet Clinic', 'Second Chance Animal Shelter']);
  });

  it('should hide the other banners from screen readers', () => {
    const hidden = [...element.querySelectorAll('.banner:not(.shown)')];

    expect(hidden.map((banner) => banner.getAttribute('aria-hidden'))).toEqual(['true', 'true']);
  });

  it('should take turns, and come back to the first ones', () => {
    vi.advanceTimersByTime(ROTATION_MS);
    fixture.detectChanges();
    expect(shownNames()).toEqual(['Happy Tails Pet Shop', 'Whiskers & Woof Grooming']);

    vi.advanceTimersByTime(ROTATION_MS);
    fixture.detectChanges();
    expect(shownNames()).toEqual(['PawCare Vet Clinic', 'Second Chance Animal Shelter']);
  });
});
