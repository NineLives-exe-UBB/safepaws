import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { Footer } from './footer';

describe('Footer', () => {
  let element: HTMLElement;

  beforeEach(async () => {
    TestBed.configureTestingModule({ providers: [provideRouter([])] });
    const fixture = TestBed.createComponent(Footer);
    await fixture.whenStable();
    element = fixture.nativeElement as HTMLElement;
  });

  it('should name the platform and the team', () => {
    expect(element.querySelector('.copyright')?.textContent).toContain('SafePaws · NineLives.exe');
  });

  it('should link to the About page and to Support our platform', () => {
    const links = [...element.querySelectorAll('.links a')].map((link) => [
      link.textContent?.trim(),
      link.getAttribute('href'),
    ]);

    expect(links).toEqual([
      ['About', '/about'],
      ['Support our platform', '/support'],
    ]);
  });
});
