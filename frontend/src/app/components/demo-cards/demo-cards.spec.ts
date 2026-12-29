import { ComponentFixture, TestBed } from '@angular/core/testing';

import { DemoCards } from './demo-cards';

describe('DemoCards', () => {
  let fixture: ComponentFixture<DemoCards>;

  const element = () => fixture.nativeElement as HTMLElement;

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [DemoCards] }).compileComponents();
    fixture = TestBed.createComponent(DemoCards);
  });

  it('should list the four test cards', () => {
    fixture.detectChanges();

    expect(element().querySelectorAll('li')).toHaveLength(4);
  });

  it('should use a second level heading by default', () => {
    fixture.detectChanges();

    expect(element().querySelector('h2')?.textContent).toBe('Demo mode — no real payment');
    expect(element().querySelector('h3')).toBeNull();
  });

  it('should use a third level heading when the page asks for it', () => {
    fixture.componentRef.setInput('headingLevel', 3);
    fixture.detectChanges();

    expect(element().querySelector('h3')?.textContent).toBe('Demo mode — no real payment');
    expect(element().querySelector('h2')).toBeNull();
  });
});
