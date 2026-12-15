import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { environment } from '../../environments/environment';
import { Stats } from '../models/stats.model';
import { StatsService } from './stats.service';

describe('StatsService', () => {
  let service: StatsService;
  let httpController: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });

    service = TestBed.inject(StatsService);
    httpController = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpController.verify();
  });

  it('should get the statistics from /api/stats', () => {
    const stats: Stats = { reunited: 5, activeLost: 12, activeFound: 7, sightings: 30, users: 9 };
    let result: Stats | undefined;

    service.getStats().subscribe((response) => (result = response));

    const request = httpController.expectOne(`${environment.apiUrl}/api/stats`);
    expect(request.request.method).toBe('GET');
    request.flush(stats);

    expect(result).toEqual(stats);
  });
});
