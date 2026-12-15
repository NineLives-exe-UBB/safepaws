import { Component } from '@angular/core';

interface Partner {
  name: string;
  image: string;
}

/** Ads of fictional partners on both sides of the page, only on wide screens. */
@Component({
  selector: 'app-partner-banners',
  templateUrl: './partner-banners.html',
  styleUrl: './partner-banners.css',
})
export class PartnerBanners {
  protected readonly left: Partner[] = [
    { name: 'PawCare Vet Clinic', image: 'partners/pawcare-vet.svg' },
    { name: 'Happy Tails Pet Shop', image: 'partners/happy-tails.svg' },
  ];

  protected readonly right: Partner[] = [
    { name: 'Second Chance Animal Shelter', image: 'partners/second-chance.svg' },
    { name: 'Whiskers & Woof Grooming', image: 'partners/whiskers-woof.svg' },
  ];
}
