import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

/** Shown for any address the app does not know, instead of quietly opening the list. */
@Component({
  selector: 'app-not-found',
  imports: [RouterLink],
  templateUrl: './not-found.html',
  styleUrl: './not-found.css',
})
export class NotFound {}
