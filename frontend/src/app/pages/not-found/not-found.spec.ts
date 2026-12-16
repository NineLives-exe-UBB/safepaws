import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { NotFound } from './not-found';

describe('NotFound', () => {
  let fixture: ComponentFixture<NotFound>;
  let element: HTMLElement;

  beforeEach(async () => {
    TestBed.configureTestingModule({ providers: [provideRouter([])] });
    fixture = TestBed.createComponent(NotFound);
    await fixture.whenStable();
    element = fixture.nativeElement as HTMLElement;
  });

  it('says that the page does not exist', () => {
    expect(element.querySelector('h1')?.textContent).toBe('This page does not exist');
  });

  it('does not pretend the address was found', () => {
    expect(element.textContent).toContain('not one of ours');
  });

  it.each([
    ['/announcements', 'See the announcements'],
    ['/map', 'Open the map'],
    ['/about', 'About SafePaws'],
  ])('offers a way to %s', (href, label) => {
    const link = Array.from(element.querySelectorAll('a')).find(
      (a) => a.textContent?.trim() === label,
    );

    expect(link?.getAttribute('href')).toBe(href);
  });
});
