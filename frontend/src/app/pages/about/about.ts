import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

import { Stats } from '../../models/stats.model';
import { StatsService } from '../../services/stats.service';

type StatsState = 'loading' | 'loaded' | 'failed';

interface StatCard {
  key: keyof Stats;
  label: string;
}

/** What SafePaws is, how it works, the team, and live numbers from the backend. */
@Component({
  selector: 'app-about',
  imports: [RouterLink],
  templateUrl: './about.html',
  styleUrl: './about.css',
})
export class About {
  private readonly statsService = inject(StatsService);

  protected readonly statsState = signal<StatsState>('loading');
  protected readonly stats = signal<Stats | null>(null);

  protected readonly statCards: StatCard[] = [
    { key: 'reunited', label: 'Pets reunited' },
    { key: 'activeLost', label: 'Lost pets being searched for' },
    { key: 'activeFound', label: 'Found pets waiting for their owner' },
    { key: 'sightings', label: 'Sightings reported' },
    { key: 'users', label: 'Neighbours on SafePaws' },
  ];

  constructor() {
    this.statsService.getStats().subscribe({
      next: (stats) => {
        this.stats.set(stats);
        this.statsState.set('loaded');
      },
      // the numbers are a bonus: without them the page simply leaves them out
      error: () => this.statsState.set('failed'),
    });
  }
}
