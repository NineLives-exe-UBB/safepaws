import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import type { Mock } from 'vitest';

import { Announcement, AnnouncementRequest } from '../../models/announcement.model';
import { AnnouncementService } from '../../services/announcement.service';
import { AuthService } from '../../services/auth.service';
import { LocationService } from '../../services/location.service';
import { AnnouncementForm } from './announcement-form';

describe('AnnouncementForm (reward)', () => {
  const announcement: Announcement = {
    id: 9,
    ownerId: 5,
    type: 'LOST',
    species: 'CAT',
    petName: 'Misi',
    breed: null,
    color: null,
    distinctiveMarks: null,
    eventDate: '2026-10-30T18:00:00',
    latitude: 46.7712,
    longitude: 23.6236,
    area: 'Mănăștur, Cluj-Napoca',
    contactName: 'Ana Pop',
    contactPhone: null,
    status: 'ACTIVE',
    createdAt: '2026-11-01T14:30:00',
    photos: [],
    reward: 200,
  };

  let update: Mock<(id: number, request: AnnouncementRequest) => unknown>;
  let fixture: ComponentFixture<AnnouncementForm>;
  let element: HTMLElement;

  /** The edit page of the announcement, which arrives with the form already valid. */
  async function render(value: Announcement = announcement): Promise<void> {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        { provide: AuthService, useValue: { user: () => ({ id: 5 }) } },
        { provide: LocationService, useValue: { getCurrentLocation: () => Promise.resolve(null) } },
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: convertToParamMap({ id: '9' }) } },
        },
        {
          provide: AnnouncementService,
          useValue: { getById: () => of(value), update, uploadPhotos: vi.fn() },
        },
      ],
    });
    fixture = TestBed.createComponent(AnnouncementForm);
    await fixture.whenStable();
    element = fixture.nativeElement as HTMLElement;
  }

  const reward = () => element.querySelector<HTMLInputElement>('#reward');

  async function typeReward(value: string): Promise<void> {
    reward()!.value = value;
    reward()!.dispatchEvent(new Event('input'));
    await fixture.whenStable();
  }

  async function chooseType(type: 'LOST' | 'FOUND'): Promise<void> {
    element.querySelector<HTMLInputElement>(`input[value="${type}"]`)!.click();
    await fixture.whenStable();
  }

  async function submit(): Promise<void> {
    element.querySelector<HTMLButtonElement>('.submit-button')!.click();
    await fixture.whenStable();
  }

  const sent = () => update.mock.calls[0][1].reward;

  beforeEach(() => {
    update = vi.fn(() => of(announcement));
  });

  it('should show the reward of the announcement and keep it', async () => {
    await render();
    expect(reward()!.value).toBe('200');

    await submit();

    expect(sent()).toBe(200);
  });

  it('should send null when the reward is emptied', async () => {
    await render();
    await typeReward('  ');

    await submit();

    expect(sent()).toBeNull();
  });

  it.each(['1', '10000'])('should accept %s', async (value) => {
    await render();
    await typeReward(value);

    await submit();

    expect(sent()).toBe(Number(value));
  });

  it.each(['0', '10001', '-5', '2.5', '1e3', 'abc'])('should reject %s', async (value) => {
    await render();
    await typeReward(value);

    await submit();

    expect(update).not.toHaveBeenCalled();
    expect(element.textContent).toContain('Enter a whole number from 1 to 10000.');
  });

  it('should be only for a lost pet, and not block a found animal', async () => {
    await render();
    await typeReward('abc');

    await chooseType('FOUND');
    expect(reward()).toBeNull();
    await submit();

    expect(sent()).toBeNull();
  });

  it('should be checked again when the type goes back to lost', async () => {
    await render();
    await typeReward('abc');
    await chooseType('FOUND');
    await chooseType('LOST');

    await submit();

    expect(update).not.toHaveBeenCalled();
  });

  it('should show the message of the backend next to the field', async () => {
    update = vi.fn(() =>
      throwError(
        () =>
          new HttpErrorResponse({
            status: 400,
            error: {
              fieldErrors: [{ field: 'reward', message: 'Reward must be between 1 and 10000' }],
            },
          }),
      ),
    );
    await render();

    await submit();

    expect(element.textContent).toContain('Reward must be between 1 and 10000.');
  });
});
