import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { environment } from '../../environments/environment';
import { AnnouncementSummary } from '../models/announcement.model';
import { User } from '../models/user.model';
import { UserService } from './user.service';

describe('UserService', () => {
  const usersUrl = `${environment.apiUrl}/api/users`;

  let service: UserService;
  let httpController: HttpTestingController;

  const user: User = {
    id: 1,
    email: 'ana@safepaws.dev',
    displayName: 'Ana Pop',
  };

  const announcement: AnnouncementSummary = {
    id: 15,
    type: 'LOST',
    petName: 'Misi',
    species: 'CAT',
    area: 'Cluj-Napoca',
    latitude: 46.7712,
    longitude: 23.6236,
    eventDate: '2026-12-10T12:00:00',
    status: 'ACTIVE',
    photos: [],
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });

    service = TestBed.inject(UserService);
    httpController = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpController.verify();
  });

  it('should update the profile display name', () => {
    const request = { displayName: 'Ana Maria' };
    let result: User | undefined;

    service.updateProfile(request).subscribe((response) => {
      result = response;
    });

    const req = httpController.expectOne(`${usersUrl}/me`);

    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual(request);

    req.flush({ ...user, displayName: 'Ana Maria' });

    expect(result).toEqual({ ...user, displayName: 'Ana Maria' });
  });

  it('should send a password change request', () => {
    const request = {
      currentPassword: 'OldPassword1!',
      newPassword: 'NewPassword1!',
    };

    let completed = false;

    service.changePassword(request).subscribe(() => {
      completed = true;
    });

    const req = httpController.expectOne(`${usersUrl}/me/password`);

    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual(request);

    req.flush(null);

    expect(completed).toBe(true);
  });

  it('should retrieve the current user announcements', () => {
    let result: AnnouncementSummary[] | undefined;

    service.getMyAnnouncements().subscribe((response) => {
      result = response;
    });

    const req = httpController.expectOne(`${usersUrl}/me/announcements`);

    expect(req.request.method).toBe('GET');

    req.flush([announcement]);

    expect(result).toEqual([announcement]);
  });
});
