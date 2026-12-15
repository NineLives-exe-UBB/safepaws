import { TestBed } from '@angular/core/testing';

import { PartnerBanners } from './partner-banners';

describe('PartnerBanners', () => {
  let element: HTMLElement;

  beforeEach(async () => {
    const fixture = TestBed.createComponent(PartnerBanners);
    await fixture.whenStable();
    element = fixture.nativeElement as HTMLElement;
  });

  it('should show two partners on each side', () => {
    expect(element.querySelectorAll('.left .banner')).toHaveLength(2);
    expect(element.querySelectorAll('.right .banner')).toHaveLength(2);
  });

  it('should label every banner as a partner', () => {
    const labels = [...element.querySelectorAll('figcaption')].map((label) =>
      label.textContent?.trim(),
    );

    expect(labels).toEqual(['Partner', 'Partner', 'Partner', 'Partner']);
  });

  it('should name every partner for screen readers', () => {
    const images = [...element.querySelectorAll('img')];

    expect(images.map((image) => image.getAttribute('alt'))).toEqual([
      'PawCare Vet Clinic',
      'Happy Tails Pet Shop',
      'Second Chance Animal Shelter',
      'Whiskers & Woof Grooming',
    ]);
    expect(images.every((image) => image.getAttribute('src')?.startsWith('partners/'))).toBe(true);
  });
});
