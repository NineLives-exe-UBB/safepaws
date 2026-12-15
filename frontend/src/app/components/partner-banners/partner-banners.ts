import { Component, DestroyRef, inject, signal } from '@angular/core';

interface Partner {
  name: string;
  image: string;
}

/** How long each partner stays before the next one fades in. */
export const ROTATION_MS = 8000;

/**
 * Ads of fictional partners on both sides of the page, only on wide screens.
 * One banner per side at a time: they take turns.
 */
@Component({
  selector: 'app-partner-banners',
  templateUrl: './partner-banners.html',
  styleUrl: './partner-banners.css',
})
export class PartnerBanners {
  protected readonly left: Partner[] = [
    { name: 'PawCare Vet Clinic', image: 'partners/pawcare-vet.jpg' },
    { name: 'Happy Tails Pet Shop', image: 'partners/happy-tails.jpg' },
  ];

  protected readonly right: Partner[] = [
    { name: 'Second Chance Animal Shelter', image: 'partners/second-chance.jpg' },
    { name: 'Whiskers & Woof Grooming', image: 'partners/whiskers-woof.jpg' },
  ];

  /** The banner shown on each side. */
  protected readonly shown = signal(0);

  constructor() {
    const timer = setInterval(
      () => this.shown.update((index) => (index + 1) % this.left.length),
      ROTATION_MS,
    );

    inject(DestroyRef).onDestroy(() => clearInterval(timer));
  }
}
