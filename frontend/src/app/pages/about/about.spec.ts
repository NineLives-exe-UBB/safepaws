import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Observable, of, Subject, throwError } from 'rxjs';

import { Stats } from '../../models/stats.model';
import { StatsService } from '../../services/stats.service';
import { About } from './about';

describe('About', () => {
  const stats: Stats = { reunited: 5, activeLost: 12, activeFound: 7, sightings: 30, users: 9 };

  let fixture: ComponentFixture<About>;
  let element: HTMLElement;

  async function render(response: Observable<Stats>): Promise<void> {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        { provide: StatsService, useValue: { getStats: () => response } },
      ],
    });
    fixture = TestBed.createComponent(About);
    await fixture.whenStable();
    element = fixture.nativeElement as HTMLElement;
  }

  const statTexts = () =>
    [...element.querySelectorAll('.stat')].map((stat) => [
      stat.querySelector('.value')?.textContent?.trim(),
      stat.querySelector('.label')?.textContent?.trim(),
    ]);

  it('should explain SafePaws, the three steps and the team', async () => {
    await render(of(stats));

    expect(element.querySelector('h1')?.textContent).toContain('About SafePaws');
    expect([...element.querySelectorAll('.steps h3')].map((h) => h.textContent?.trim())).toEqual([
      'Post',
      'Neighbours help',
      'Reunited',
    ]);
    expect(element.querySelector('.team')?.textContent).toContain('NineLives.exe');
  });

  it('should show the five numbers of the platform', async () => {
    await render(of(stats));

    expect(statTexts()).toEqual([
      ['5', 'Pets reunited'],
      ['12', 'Lost pets being searched for'],
      ['7', 'Found pets waiting for their owner'],
      ['30', 'Sightings reported'],
      ['9', 'Neighbours on SafePaws'],
    ]);
  });

  it('should say the numbers are loading until they arrive', async () => {
    const response = new Subject<Stats>();
    await render(response);

    expect(element.querySelector('.loading')?.textContent?.trim()).toBe('Loading the numbers...');

    response.next(stats);
    await fixture.whenStable();

    expect(element.querySelector('.loading')).toBeNull();
    expect(statTexts()).toHaveLength(5);
  });

  it('should leave the numbers out quietly when they cannot be loaded', async () => {
    await render(throwError(() => new Error('offline')));

    expect(element.querySelector('.stats')).toBeNull();
    expect(element.querySelector('.how')).not.toBeNull();
  });
});
