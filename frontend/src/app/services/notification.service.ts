import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { catchError, Observable, of, throwError } from 'rxjs';
import { environment } from '../../environments/environment';
import { UnreadCountResponse } from '../models/message.model';
import { AreaNotification, NotificationArea } from '../models/notification.model';

/** The notification endpoints (api.md 3.6). All of them need a logged-in user. */
@Injectable({
  providedIn: 'root',
})
export class NotificationService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = environment.apiUrl;

  /** The saved area, or null when the user has not chosen one (the backend answers 404). */
  getArea(): Observable<NotificationArea | null> {
    return this.http
      .get<NotificationArea>(`${this.apiUrl}/notifications/area`)
      .pipe(
        catchError((error: unknown) =>
          error instanceof HttpErrorResponse && error.status === 404
            ? of(null)
            : throwError(() => error),
        ),
      );
  }

  saveArea(area: NotificationArea): Observable<NotificationArea> {
    return this.http.put<NotificationArea>(`${this.apiUrl}/notifications/area`, area);
  }

  deleteArea(): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/notifications/area`);
  }

  /** Up to 50 notifications, newest first. */
  getAll(): Observable<AreaNotification[]> {
    return this.http.get<AreaNotification[]>(`${this.apiUrl}/notifications`);
  }

  getUnreadCount(): Observable<UnreadCountResponse> {
    return this.http.get<UnreadCountResponse>(`${this.apiUrl}/notifications/unread-count`);
  }

  markAsRead(id: number): Observable<void> {
    return this.http.patch<void>(`${this.apiUrl}/notifications/${id}/read`, null);
  }

  markAllAsRead(): Observable<void> {
    return this.http.patch<void>(`${this.apiUrl}/notifications/read-all`, null);
  }
}
