import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../environments/environment';
import { AnnouncementSummary } from '../models/announcement.model';
import { ChangePasswordRequest, UpdateProfileRequest, User } from '../models/user.model';

/** The logged-in user's own account and announcements. */
@Injectable({
  providedIn: 'root',
})
export class UserService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = environment.apiUrl;

  updateProfile(request: UpdateProfileRequest): Observable<User> {
    return this.http.put<User>(`${this.apiUrl}/users/me`, request);
  }

  changePassword(request: ChangePasswordRequest): Observable<void> {
    return this.http.put<void>(`${this.apiUrl}/users/me/password`, request);
  }

  getMyAnnouncements(): Observable<AnnouncementSummary[]> {
    return this.http.get<AnnouncementSummary[]>(`${this.apiUrl}/users/me/announcements`);
  }
}
