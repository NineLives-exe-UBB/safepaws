import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

/** At the bottom of every page; on a small phone it is also the way to the About page. */
@Component({
  selector: 'app-footer',
  imports: [RouterLink],
  templateUrl: './footer.html',
  styleUrl: './footer.css',
})
export class Footer {
  protected readonly year = new Date().getFullYear();
}
