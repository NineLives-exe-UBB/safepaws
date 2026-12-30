import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  Announcement,
  AnnouncementRequest,
  AnnouncementStatus,
  AnnouncementSummary,
} from '../models/announcement.model';
import {
  AnnouncementFilters,
  DEFAULT_FILTERS,
  MAX_RADIUS_KM,
  UserLocation,
  needsLocation,
  toQueryParams,
} from '../models/announcement-filters.model';
import { BoostRequest, BoostResponse } from '../models/boost.model';
import { Photo } from '../models/photo.model';

@Injectable({
  providedIn: 'root',
})
export class AnnouncementService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = environment.apiUrl;

  getAll(
    filters: AnnouncementFilters = DEFAULT_FILTERS,
    location: UserLocation | null = null,
  ): Observable<AnnouncementSummary[]> {
    const params: Record<string, string> = {
      ...toQueryParams(filters),
      status: filters.status,
      sort: filters.sort,
    };
    delete params['radiusKm'];
    // With a location the backend also filters by radius (10 km when none is sent) and leaves out
    // announcements without coordinates, so it is only sent when the user asked for distance.
    if (location && needsLocation(filters)) {
      params['lat'] = String(location.latitude);
      params['lng'] = String(location.longitude);
      params['radiusKm'] = String(filters.radiusKm ?? MAX_RADIUS_KM);
    }
    return this.http.get<AnnouncementSummary[]>(`${this.apiUrl}/announcements`, { params });
  }

  getById(id: number): Observable<Announcement> {
    return this.http.get<Announcement>(`${this.apiUrl}/announcements/${id}`);
  }

  create(announcement: AnnouncementRequest): Observable<Announcement> {
    return this.http.post<Announcement>(`${this.apiUrl}/announcements`, announcement);
  }

  update(id: number, announcement: AnnouncementRequest): Observable<Announcement> {
    return this.http.put<Announcement>(`${this.apiUrl}/announcements/${id}`, announcement);
  }

  updateStatus(id: number, status: AnnouncementStatus): Observable<Announcement> {
    return this.http.patch<Announcement>(`${this.apiUrl}/announcements/${id}/status`, { status });
  }

  /** Pays for a boost with a demo card. */
  boost(id: number, payment: BoostRequest): Observable<BoostResponse> {
    return this.http.post<BoostResponse>(`${this.apiUrl}/announcements/${id}/boost`, payment);
  }

  /** The photo marked as main, or the first one; null when there are no photos. */
  mainPhotoUrl(photos: Photo[]): string | null {
    const mainPhoto = photos.find((photo) => photo.isMain) ?? photos[0];
    return mainPhoto ? this.photoUrl(mainPhoto) : null;
  }

  /** The backend sends the photo path, e.g. /photos/3. */
  photoUrl(photo: Photo): string {
    return `${this.apiUrl}${photo.url}`;
  }

  posterUrl(id: number): string {
    return `${this.apiUrl}/announcements/${id}/poster`;
  }

  uploadPhotos(id: number, files: File[]): Observable<Photo[]> {
    const formData = new FormData();
    files.forEach((file) => formData.append('files', file));
    return this.http.post<Photo[]>(`${this.apiUrl}/announcements/${id}/photos`, formData);
  }
}
