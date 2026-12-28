import { ComponentFixture, TestBed } from '@angular/core/testing';
import { AnnouncementBadges } from './announcement-badges';

describe('AnnouncementBadges', () => {
  let fixture: ComponentFixture<AnnouncementBadges>;

  async function render(inputs: Record<string, unknown>): Promise<string[]> {
    fixture = TestBed.createComponent(AnnouncementBadges);
    // an active announcement, unless the test says otherwise
    fixture.componentRef.setInput('status', 'ACTIVE');
    Object.entries(inputs).forEach(([name, value]) => fixture.componentRef.setInput(name, value));
    await fixture.whenStable();

    return [...(fixture.nativeElement as HTMLElement).querySelectorAll('.badge')].map(
      (badge) => badge.textContent?.trim() ?? '',
    );
  }

  it('should show nothing without a reward or a boost', async () => {
    expect(await render({ reward: null, boostedUntil: null })).toEqual([]);
    expect(await render({})).toEqual([]);
  });

  it('should show the reward in lei', async () => {
    expect(await render({ reward: 200 })).toEqual(['Reward: 200 lei']);
  });

  it('should show "Boosted" while the end is in the future', async () => {
    expect(await render({ boostedUntil: '2099-01-01T00:00:00' })).toEqual(['Boosted']);
  });

  it('should not show "Boosted" after the boost has ended', async () => {
    expect(await render({ boostedUntil: '2020-01-01T00:00:00' })).toEqual([]);
  });

  it('should not show "Boosted" on a resolved announcement, even before the boost ends', async () => {
    expect(await render({ status: 'RESOLVED', boostedUntil: '2099-01-01T00:00:00' })).toEqual([]);
  });
});
