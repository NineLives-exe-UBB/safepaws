import { HttpErrorResponse } from '@angular/common/http';
import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { Observable, of, throwError } from 'rxjs';
import type { Mock } from 'vitest';

import { Announcement, AnnouncementRequest } from '../../models/announcement.model';
import { AnnouncementService } from '../../services/announcement.service';
import { AuthService } from '../../services/auth.service';
import { LocationService } from '../../services/location.service';
import { AnnouncementForm } from './announcement-form';
import { testAnnouncement } from '../../testing/fixtures';

describe('AnnouncementForm (edit)', () => {
  const announcement = testAnnouncement({
    type: 'FOUND',
    species: 'DOG',
    petName: 'Rex',
    color: 'Brown',
    contactPhone: '0712345678',
  });

  const currentUser = signal<{ id: number; email: string; displayName: string } | null>(null);

  let getById: Mock<(id: number) => Observable<Announcement>>;
  let update: Mock<(id: number, request: AnnouncementRequest) => Observable<Announcement>>;
  let create: Mock;
  let fixture: ComponentFixture<AnnouncementForm>;
  let element: HTMLElement;

  async function render(): Promise<void> {
    TestBed.configureTestingModule({
      imports: [AnnouncementForm],
      providers: [
        provideRouter([]),
        { provide: AuthService, useValue: { user: currentUser } },
        {
          provide: LocationService,
          useValue: { getCurrentLocation: vi.fn().mockResolvedValue(null) },
        },
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: convertToParamMap({ id: '9' }) } },
        },
        {
          provide: AnnouncementService,
          useValue: { getById, update, create, uploadPhotos: vi.fn() },
        },
      ],
    });
    fixture = TestBed.createComponent(AnnouncementForm);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    element = fixture.nativeElement as HTMLElement;
  }

  const input = (id: string) => element.querySelector<HTMLInputElement>(`#${id}`)!;
  const submit = () => element.querySelector<HTMLButtonElement>('.submit-button')!;

  function type(id: string, value: string): void {
    input(id).value = value;
    input(id).dispatchEvent(new Event('input'));
    fixture.detectChanges();
  }

  beforeEach(() => {
    vi.useRealTimers();
    currentUser.set({ id: 5, email: 'owner@example.com', displayName: 'Test Owner' });
    getById = vi.fn(() => of(announcement));
    update = vi.fn(() => of(announcement));
    create = vi.fn();
  });

  it('should load the announcement of the URL into the form', async () => {
    await render();

    expect(getById).toHaveBeenCalledWith(9);
    expect(element.querySelector('h1')?.textContent).toContain('Edit announcement');
    expect(input('petName').value).toBe('Rex');
    expect(input('area').value).toBe('Mănăștur, Cluj-Napoca');
    expect(input('eventDate').value).toBe('2026-10-30T18:00');
    expect(element.querySelector<HTMLInputElement>('input[value="FOUND"]')!.checked).toBe(true);
    expect(submit().textContent?.trim()).toBe('Save changes');
  });

  it('should not save before something is changed', async () => {
    await render();

    expect(submit().disabled).toBe(true);
    submit().closest('form')!.dispatchEvent(new Event('submit'));
    expect(update).not.toHaveBeenCalled();
  });

  it('should let the changes be saved, but not once they are undone', async () => {
    await render();

    type('petName', 'Rexy');
    expect(submit().disabled).toBe(false);

    type('petName', 'Rex');
    expect(submit().disabled).toBe(true);
  });

  it('should offer to cancel, back to the announcement', async () => {
    await render();

    expect(element.querySelector('.cancel-button')?.getAttribute('href')).toBe('/announcements/9');
  });

  it('should keep the contact name of the announcement, not the display name', async () => {
    await render();

    expect(input('contactName').value).toBe('Ana Pop');
  });

  it('should save with PUT on the same announcement, never creates a new one', async () => {
    await render();

    type('petName', 'Rexy');
    submit().click();
    fixture.detectChanges();

    expect(create).not.toHaveBeenCalled();
    expect(update).toHaveBeenCalledTimes(1);
    const [id, request] = update.mock.calls[0];
    expect(id).toBe(9);
    expect(request.petName).toBe('Rexy');
    expect(request.type).toBe('FOUND');
    expect(request.latitude).toBe(46.7712);
    expect(element.textContent).toContain('Your changes were saved.');
  });

  it('should not let another user edit the announcement', async () => {
    currentUser.set({ id: 8, email: 'other@example.com', displayName: 'Other' });

    await render();

    expect(element.textContent).toContain('You can only change your own announcements.');
    expect(submit().disabled).toBe(false);
    submit().click();
    expect(update).not.toHaveBeenCalled();
  });

  it('should say so when the backend refuses with 403', async () => {
    update = vi.fn(() => throwError(() => new HttpErrorResponse({ status: 403 })));

    await render();
    type('petName', 'Rexy');
    submit().click();
    fixture.detectChanges();

    expect(element.textContent).toContain('You can only change your own announcements.');
  });

  it('should say so when the announcement does not exist', async () => {
    getById = vi.fn(() => throwError(() => new HttpErrorResponse({ status: 404 })));

    await render();

    expect(element.textContent).toContain('This announcement does not exist.');
    expect(update).not.toHaveBeenCalled();
  });

  it('should not mark a new photo as main when the announcement already has photos', async () => {
    getById = vi.fn(() =>
      of({ ...announcement, photos: [{ id: 1, url: '/photos/1', isMain: true }] }),
    );
    URL.createObjectURL = vi.fn(() => 'blob:preview');

    await render();
    const photoInput = input('photos');
    Object.defineProperty(photoInput, 'files', {
      value: [new File(['x'], 'new.jpg', { type: 'image/jpeg' })],
    });
    photoInput.dispatchEvent(new Event('change'));
    fixture.detectChanges();

    expect(element.querySelector('.photo-preview')).not.toBeNull();
    expect(element.querySelector('.main-photo-label')).toBeNull();
  });
});
