import { Component, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

interface Cost {
  title: string;
  description: string;
}

/** A donation page for the demo: no money is taken. */
@Component({
  selector: 'app-support',
  imports: [RouterLink],
  templateUrl: './support.html',
  styleUrl: './support.css',
})
export class Support {
  protected readonly amounts = [10, 25, 50];

  protected readonly costs: Cost[] = [
    {
      title: 'Servers',
      description: 'Keeping SafePaws online, fast and free for every owner and neighbour.',
    },
    {
      title: 'Posters',
      description: 'Printing posters with QR codes for owners who cannot print them at home.',
    },
    {
      title: 'Shelters',
      description: 'Helping partner shelters care for found pets until their owners come.',
    },
  ];

  /** The amount that was clicked; null until then. */
  protected readonly chosenAmount = signal<number | null>(null);

  protected donate(amount: number): void {
    this.chosenAmount.set(amount);
  }
}
