import { Component, input } from '@angular/core';

/**
 * The test cards of the demo payments. The heading level is chosen by the page: a section of the
 * boost page, a subsection of the payment on the tag checkout.
 */
@Component({
  selector: 'app-demo-cards',
  templateUrl: './demo-cards.html',
  styleUrl: './demo-cards.css',
  host: { class: 'demo' },
})
export class DemoCards {
  readonly headingLevel = input<2 | 3>(2);
}
