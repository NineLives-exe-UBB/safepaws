import { provideHttpClient } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { environment } from '../../../environments/environment';
import { AnnouncementSummary } from '../../models/announcement.model';
import { AnnouncementCard } from './announcement-card';
import { provideRouter } from '@angular/router';

describe('AnnouncementCard', () => {
  const announcement: AnnouncementSummary = {
    id: 15,
    type: 'LOST',
    petName: 'Misi',
    species: 'CAT',
    area: 'Mănăștur, Cluj-Napoca',
    latitude: 46.7712,
    longitude: 23.6236,
    eventDate: '2026-10-30T18:00:00',
    status: 'ACTIVE',
    photos: [
      { id: 3, url: '/photos/3', isMain: false },
      { id: 4, url: '/photos/4', isMain: true },
    ],
  };

  let fixture: ComponentFixture<AnnouncementCard>;

  async function render(value: AnnouncementSummary): Promise<HTMLElement> {
    fixture = TestBed.createComponent(AnnouncementCard);
    fixture.componentRef.setInput('announcement', value);
    await fixture.whenStable();
    return fixture.nativeElement as HTMLElement;
  }

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AnnouncementCard],
      providers: [provideHttpClient(), provideRouter([])],
    }).compileComponents();
  });

  it('should show the species, area and date', async () => {
    const compiled = await render(announcement);

    expect(compiled.querySelector('.species')?.textContent).toContain('Cat');
    expect(compiled.querySelector('.area')?.textContent).toContain('Mănăștur, Cluj-Napoca');
    expect(compiled.querySelector('.date')?.textContent).toContain('30 Oct 2026, 18:00');
  });

  it('should show the pet name when there is one', async () => {
    const compiled = await render(announcement);

    expect(compiled.querySelector('.pet-name')?.textContent).toContain('Misi');
  });

  it('should show the reward and the boost badges only when they apply', async () => {
    const plain = await render(announcement);
    expect(plain.querySelector('.badge')).toBeNull();

    const badges = await render({
      ...announcement,
      reward: 200,
      boostedUntil: '2099-01-01T00:00:00',
    });

    expect(badges.querySelector('.reward')?.textContent).toBe('Reward: 200 lei');
    expect(badges.querySelector('.boosted')?.textContent).toBe('Boosted');
  });

  it('should not show a pet name when there is none', async () => {
    const compiled = await render({ ...announcement, petName: null });

    expect(compiled.querySelector('.pet-name')).toBeNull();
  });

  it('should show a readable species name', async () => {
    const compiled = await render({ ...announcement, species: 'OTHER' });

    expect(compiled.querySelector('.species')?.textContent).toContain('Other');
  });

  it('should show the distance when it is known', async () => {
    const compiled = await render({ ...announcement, distanceKm: 1.234 });

    expect(compiled.querySelector('.distance')?.textContent).toContain('1.2 km away');
  });

  it('should not show a distance when it is not known', async () => {
    const withoutDistance = await render(announcement);
    expect(withoutDistance.querySelector('.distance')).toBeNull();

    const nullDistance = await render({ ...announcement, distanceKm: null });
    expect(nullDistance.querySelector('.distance')).toBeNull();
  });

  it('should show the readable LOST label', async () => {
    const compiled = await render(announcement);
    const label = compiled.querySelector('.label');

    expect(label?.textContent?.trim()).toBe('Lost');
    expect(label?.classList).toContain('lost');
  });

  it('should show the readable FOUND label', async () => {
    const compiled = await render({ ...announcement, type: 'FOUND' });
    const label = compiled.querySelector('.label');

    expect(label?.textContent?.trim()).toBe('Found');
    expect(label?.classList).toContain('found');
  });

  it('should show the main photo', async () => {
    const compiled = await render(announcement);

    expect(compiled.querySelector('img')?.getAttribute('src')).toBe(
      `${environment.apiUrl}/photos/4`,
    );
  });

  it('should show the first photo when none is marked as main', async () => {
    const compiled = await render({
      ...announcement,
      photos: [{ id: 3, url: '/photos/3', isMain: false }],
    });

    expect(compiled.querySelector('img')?.getAttribute('src')).toBe(
      `${environment.apiUrl}/photos/3`,
    );
  });

  it('should show a placeholder when there are no photos', async () => {
    const compiled = await render({ ...announcement, photos: [] });

    expect(compiled.querySelector('img')).toBeNull();
    expect(compiled.querySelector('.no-photo')).toBeTruthy();
  });

  it('should link the poster button to the poster endpoint', async () => {
    const compiled = await render(announcement);
    const button = compiled.querySelector('.poster-button');

    expect(button?.textContent).toContain('Download poster');
    expect(button?.getAttribute('href')).toBe(`${environment.apiUrl}/announcements/15/poster`);
  });

  it('should link to the details page of the announcement', async () => {
    const compiled = await render(announcement);

    expect(compiled.querySelector('.card-link')?.getAttribute('href')).toBe(
      `/announcements/${announcement.id}`,
    );
  });

  it('should mark a resolved announcement', async () => {
    const compiled = await render({ ...announcement, status: 'RESOLVED' });

    expect(compiled.querySelector('.resolved-badge')?.textContent?.trim()).toBe('Resolved');
    expect(compiled.querySelector('.card')?.classList).toContain('resolved');
  });

  it('should not mark an active announcement as resolved', async () => {
    const compiled = await render(announcement);

    expect(compiled.querySelector('.resolved-badge')).toBeNull();
    expect(compiled.querySelector('.card')?.classList).not.toContain('resolved');
  });
});
