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
  private readonly url = `${environment.apiUrl}/notifications`;

  /** The saved area, or null when the user has not chosen one (the backend answers 404). */
  getArea(): Observable<NotificationArea | null> {
    return this.http
      .get<NotificationArea>(`${this.url}/area`)
      .pipe(
        catchError((error: unknown) =>
          error instanceof HttpErrorResponse && error.status === 404
            ? of(null)
            : throwError(() => error),
        ),
      );
  }

  saveArea(area: NotificationArea): Observable<NotificationArea> {
    return this.http.put<NotificationArea>(`${this.url}/area`, area);
  }

  deleteArea(): Observable<void> {
    return this.http.delete<void>(`${this.url}/area`);
  }

  /** Up to 50 notifications, newest first. */
  getAll(): Observable<AreaNotification[]> {
    return this.http.get<AreaNotification[]>(this.url);
  }

  getUnreadCount(): Observable<UnreadCountResponse> {
    return this.http.get<UnreadCountResponse>(`${this.url}/unread-count`);
  }

  markAsRead(id: number): Observable<void> {
    return this.http.patch<void>(`${this.url}/${id}/read`, null);
  }

  markAllAsRead(): Observable<void> {
    return this.http.patch<void>(`${this.url}/read-all`, null);
  }
}
