import { Component, inject } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, provideRouter, RouteReuseStrategy } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';

import { ReloadOnParamChange } from './route-reuse';

@Component({ template: '{{ id }}' })
class Page {
  readonly id = inject(ActivatedRoute).snapshot.paramMap.get('id');
}

describe('ReloadOnParamChange', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([
          { path: 'reloaded/:id', component: Page, data: { reloadOnParamChange: true } },
          { path: 'kept/:id', component: Page },
        ]),
        { provide: RouteReuseStrategy, useClass: ReloadOnParamChange },
      ],
    });
  });

  it('should create the page again for another parameter', async () => {
    const harness = await RouterTestingHarness.create('/reloaded/1');

    const second = await harness.navigateByUrl('/reloaded/2', Page);

    expect(second.id).toBe('2');
  });

  it('should keep the page when only the query changes', async () => {
    const harness = await RouterTestingHarness.create();
    const first = await harness.navigateByUrl('/reloaded/1', Page);

    expect(await harness.navigateByUrl('/reloaded/1?tab=map', Page)).toBe(first);
  });

  it('should keep the page of the other routes, as Angular does', async () => {
    const harness = await RouterTestingHarness.create();
    const first = await harness.navigateByUrl('/kept/1', Page);

    expect(await harness.navigateByUrl('/kept/2', Page)).toBe(first);
  });
});
