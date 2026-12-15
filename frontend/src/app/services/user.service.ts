import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../environments/environment';
import { AnnouncementSummary } from '../models/announcement.model';
import { User } from '../models/user.model';

export interface UpdateProfileRequest {
  displayName: string;
}

export interface ChangePasswordRequest {
  currentPassword: string;
  newPassword: string;
}

@Injectable({
  providedIn: 'root',
})
export class UserService {
  private readonly http = inject(HttpClient);
  private readonly usersUrl = `${environment.apiUrl}/api/users`;

  updateProfile(request: UpdateProfileRequest): Observable<User> {
    return this.http.put<User>(`${this.usersUrl}/me`, request);
  }

  changePassword(request: ChangePasswordRequest): Observable<void> {
    return this.http.put<void>(`${this.usersUrl}/me/password`, request);
  }

  getMyAnnouncements(): Observable<AnnouncementSummary[]> {
    return this.http.get<AnnouncementSummary[]>(`${this.usersUrl}/me/announcements`);
  }
}
