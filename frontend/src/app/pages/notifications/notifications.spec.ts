import { provideHttpClient } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { of, throwError } from 'rxjs';

import { AreaNotification } from '../../models/notification.model';
import { NotificationService } from '../../services/notification.service';
import { Notifications } from './notifications';

import { HttpErrorResponse } from '@angular/common/http';

describe('Notifications', () => {
  let fixture: ComponentFixture<Notifications>;
  let compiled: HTMLElement;
  let router: Router;

  const olderNotification: AreaNotification = {
    id: 1,
    announcement: {
      id: 101,
      type: 'LOST',
      species: 'CAT',
      petName: 'Misi',
      area: 'Cluj-Napoca',
    },
    createdAt: '2026-12-10T10:00:00',
    read: false,
  };

  const newerNotification: AreaNotification = {
    id: 2,
    announcement: {
      id: 102,
      type: 'FOUND',
      species: 'DOG',
      petName: 'Rex',
      area: 'Satu Mare',
    },
    createdAt: '2026-12-12T10:00:00',
    read: true,
  };

  const notificationServiceMock = {
    getAll: vi.fn(),
    markAsRead: vi.fn(),
  };

  beforeEach(async () => {
    vi.clearAllMocks();

    notificationServiceMock.getAll.mockReturnValue(of([olderNotification, newerNotification]));
    notificationServiceMock.markAsRead.mockReturnValue(of(void 0));

    await TestBed.configureTestingModule({
      imports: [Notifications],
      providers: [
        provideHttpClient(),
        provideRouter([]),
        {
          provide: NotificationService,
          useValue: notificationServiceMock,
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(Notifications);
    compiled = fixture.nativeElement as HTMLElement;
    router = TestBed.inject(Router);

    fixture.detectChanges();
  });

  it('should create the component', () => {
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('should load notifications when the component initializes', () => {
    expect(notificationServiceMock.getAll).toHaveBeenCalledTimes(1);
    expect(compiled.textContent).toContain('Notifications');
  });

  it('should display notifications newest first', () => {
    const items = compiled.querySelectorAll('.notification-item');

    expect(items.length).toBe(2);
    expect(items[0].textContent).toContain('Rex');
    expect(items[1].textContent).toContain('Misi');
  });

  it('should display the empty state when there are no notifications', () => {
    notificationServiceMock.getAll.mockReturnValue(of([]));

    fixture = TestBed.createComponent(Notifications);
    compiled = fixture.nativeElement as HTMLElement;
    fixture.detectChanges();

    expect(compiled.textContent).toContain('No notifications yet.');
  });

  it('should filter notifications to show only unread ones', () => {
    const unreadButton = Array.from(compiled.querySelectorAll('button')).find(
      (button) => button.textContent?.trim() === 'Unread',
    );

    expect(unreadButton).toBeTruthy();

    unreadButton?.click();
    fixture.detectChanges();

    const items = compiled.querySelectorAll('.notification-item');

    expect(items.length).toBe(1);
    expect(items[0].textContent).toContain('Misi');
    expect(items[0].textContent).not.toContain('Rex');
  });

  it('should display the unread empty state when all notifications are read', () => {
    notificationServiceMock.getAll.mockReturnValue(
      of([
        {
          ...olderNotification,
          read: true,
        },
        newerNotification,
      ]),
    );

    fixture = TestBed.createComponent(Notifications);
    compiled = fixture.nativeElement as HTMLElement;
    fixture.detectChanges();

    const unreadButton = Array.from(compiled.querySelectorAll('button')).find(
      (button) => button.textContent?.trim() === 'Unread',
    );

    unreadButton?.click();
    fixture.detectChanges();

    expect(compiled.textContent).toContain('No unread notifications.');
  });

  it('should mark an unread notification as read and navigate to its announcement', () => {
    const navigateSpy = vi.spyOn(router, 'navigate');

    const firstItem = compiled.querySelector('.notification-item') as HTMLButtonElement;

    // The list is newest first, so select the second item (Misi).
    const unreadItem = compiled.querySelectorAll('.notification-item')[1] as HTMLButtonElement;

    expect(firstItem.textContent).toContain('Rex');

    unreadItem.click();
    fixture.detectChanges();

    expect(notificationServiceMock.markAsRead).toHaveBeenCalledWith(1);

    expect(navigateSpy).toHaveBeenCalledWith(['/announcements', 101]);
  });

  it('should navigate without marking an already-read notification as read', () => {
    const navigateSpy = vi.spyOn(router, 'navigate');

    const readItem = compiled.querySelectorAll('.notification-item')[0] as HTMLButtonElement;

    readItem.click();
    fixture.detectChanges();

    expect(notificationServiceMock.markAsRead).not.toHaveBeenCalled();

    expect(navigateSpy).toHaveBeenCalledWith(['/announcements', 102]);
  });

  it('should still navigate if marking a notification as read fails', () => {
    notificationServiceMock.markAsRead.mockReturnValue(
      throwError(
        () =>
          new HttpErrorResponse({
            status: 500,
            error: {
              message: 'Could not mark notification as read',
            },
          }),
      ),
    );

    const navigateSpy = vi.spyOn(router, 'navigate');

    const unreadItem = compiled.querySelectorAll('.notification-item')[1] as HTMLButtonElement;

    unreadItem.click();
    fixture.detectChanges();

    expect(notificationServiceMock.markAsRead).toHaveBeenCalledWith(1);

    expect(navigateSpy).toHaveBeenCalledWith(['/announcements', 101]);

    expect(compiled.textContent).toContain('Could not mark the notification as read.');
  });

  it('should display an error when loading notifications fails', () => {
    notificationServiceMock.getAll.mockReturnValue(
      throwError(
        () =>
          new HttpErrorResponse({
            status: 500,
            error: {
              message: 'Could not load notifications',
            },
          }),
      ),
    );

    fixture = TestBed.createComponent(Notifications);
    compiled = fixture.nativeElement as HTMLElement;
    fixture.detectChanges();

    expect(compiled.textContent).toContain('Could not load your notifications.');

    expect(compiled.textContent).toContain("We couldn't load your notifications.");
  });

  it('should retry loading notifications', () => {
    notificationServiceMock.getAll.mockReturnValueOnce(
      throwError(() => new Error('Network error')),
    );

    fixture = TestBed.createComponent(Notifications);
    compiled = fixture.nativeElement as HTMLElement;
    fixture.detectChanges();

    const callsBeforeRetry = notificationServiceMock.getAll.mock.calls.length;

    notificationServiceMock.getAll.mockReturnValue(of([olderNotification]));

    const retryButton = Array.from(compiled.querySelectorAll('button')).find(
      (button) => button.textContent?.trim() === 'Try again',
    );

    retryButton?.click();
    fixture.detectChanges();

    expect(notificationServiceMock.getAll).toHaveBeenCalledTimes(callsBeforeRetry + 1);
    expect(compiled.querySelectorAll('.notification-item').length).toBe(1);
  });
});
