import { HttpErrorResponse, provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../environments/environment';
import { NotificationArea } from '../models/notification.model';
import { NotificationService } from './notification.service';

describe('NotificationService', () => {
  const url = `${environment.apiUrl}/notifications`;
  const area: NotificationArea = { latitude: 46.7571, longitude: 23.5547, radiusKm: 5 };

  let service: NotificationService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(NotificationService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('should get the saved area', () => {
    let result: NotificationArea | null | undefined;

    service.getArea().subscribe((value) => (result = value));
    http.expectOne(`${url}/area`).flush(area);

    expect(result).toEqual(area);
  });

  it('should give null when no area is set', () => {
    let result: NotificationArea | null | undefined;

    service.getArea().subscribe((value) => (result = value));
    http.expectOne(`${url}/area`).flush({}, { status: 404, statusText: 'Not Found' });

    expect(result).toBeNull();
  });

  it('should pass on the other errors of the area', () => {
    let error: HttpErrorResponse | undefined;

    service.getArea().subscribe({ error: (value: HttpErrorResponse) => (error = value) });
    http.expectOne(`${url}/area`).flush({}, { status: 500, statusText: 'Server Error' });

    expect(error?.status).toBe(500);
  });

  it('should save the area', () => {
    service.saveArea(area).subscribe();
    const request = http.expectOne(`${url}/area`);
    request.flush(area);

    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual(area);
  });

  it('should remove the area', () => {
    service.deleteArea().subscribe();
    const request = http.expectOne(`${url}/area`);
    request.flush(null);

    expect(request.request.method).toBe('DELETE');
  });

  it('should get the notifications', () => {
    service.getAll().subscribe();
    const request = http.expectOne(url);
    request.flush([]);

    expect(request.request.method).toBe('GET');
  });

  it('should get the number of unread notifications', () => {
    let count: number | undefined;

    service.getUnreadCount().subscribe((response) => (count = response.count));
    http.expectOne(`${url}/unread-count`).flush({ count: 2 });

    expect(count).toBe(2);
  });

  it('should mark one notification as read', () => {
    service.markAsRead(7).subscribe();
    const request = http.expectOne(`${url}/7/read`);
    request.flush(null);

    expect(request.request.method).toBe('PATCH');
  });

  it('should mark all notifications as read', () => {
    service.markAllAsRead().subscribe();
    const request = http.expectOne(`${url}/read-all`);
    request.flush(null);

    expect(request.request.method).toBe('PATCH');
  });
});
