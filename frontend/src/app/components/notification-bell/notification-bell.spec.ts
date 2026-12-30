import { HttpErrorResponse } from '@angular/common/http';
import { Component } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { Observable, Subject, of, throwError } from 'rxjs';
import type { Mock } from 'vitest';

import { AreaNotification, NotificationArea } from '../../models/notification.model';
import { NotificationService } from '../../services/notification.service';
import { NotificationBell } from './notification-bell';

@Component({ template: '' })
class Page {}

describe('NotificationBell', () => {
  const notifications: AreaNotification[] = [
    {
      id: 8,
      announcement: {
        id: 31,
        type: 'LOST',
        species: 'DOG',
        petName: 'Bruno',
        area: 'Grigorescu, Cluj-Napoca',
      },
      createdAt: '2026-11-26T10:05:00',
      read: false,
    },
    {
      id: 7,
      announcement: {
        id: 30,
        type: 'FOUND',
        species: 'CAT',
        petName: null,
        area: 'Mănăștur, Cluj-Napoca',
      },
      createdAt: '2026-11-25T09:00:00',
      read: true,
    },
  ];

  let service: {
    getUnreadCount: Mock<() => Observable<{ count: number }>>;
    getAll: Mock<() => Observable<AreaNotification[]>>;
    getArea: Mock<() => Observable<NotificationArea | null>>;
    markAsRead: Mock<(id: number) => Observable<void>>;
    markAllAsRead: Mock<() => Observable<void>>;
  };
  let fixture: ComponentFixture<NotificationBell>;
  let element: HTMLElement;

  const find = <T extends HTMLElement = HTMLElement>(selector: string) =>
    element.querySelector<T>(selector);
  const text = (selector: string) => find(selector)?.textContent?.replace(/\s+/g, ' ').trim();
  const items = () => [...element.querySelectorAll<HTMLAnchorElement>('.item')];

  /** Runs the timers that are due and updates the page. */
  async function settle(ms = 0): Promise<void> {
    await vi.advanceTimersByTimeAsync(ms);
    fixture.detectChanges();
  }

  async function render(): Promise<void> {
    fixture = TestBed.createComponent(NotificationBell);
    element = fixture.nativeElement as HTMLElement;
    document.body.appendChild(element);
    await settle();
  }

  async function open(): Promise<void> {
    find<HTMLButtonElement>('.bell')!.click();
    await settle();
  }

  beforeEach(() => {
    vi.useFakeTimers();
    service = {
      getUnreadCount: vi.fn(() => of({ count: 1 })),
      getAll: vi.fn(() => of(notifications)),
      getArea: vi.fn(() => of({ latitude: 46.77, longitude: 23.6, radiusKm: 5 })),
      markAsRead: vi.fn((_id: number) => of(undefined)),
      markAllAsRead: vi.fn(() => of(undefined)),
    };
    TestBed.configureTestingModule({
      providers: [
        provideRouter([{ path: '**', component: Page }]),
        { provide: NotificationService, useValue: service },
      ],
    });
  });

  afterEach(() => {
    element.remove();
    vi.useRealTimers();
  });

  describe('the number', () => {
    it('should be asked when the bell appears and every 30 seconds', async () => {
      await render();
      expect(service.getUnreadCount).toHaveBeenCalledTimes(1);
      expect(text('.bell-count')).toBe('1');

      service.getUnreadCount.mockReturnValue(of({ count: 4 }));
      await settle(30_000);

      expect(service.getUnreadCount).toHaveBeenCalledTimes(2);
      expect(text('.bell-count')).toBe('4');
      expect(find('.bell')?.getAttribute('aria-label')).toBe('Notifications, 4 unread');
    });

    it('should not be shown when everything is read', async () => {
      service.getUnreadCount.mockReturnValue(of({ count: 0 }));
      await render();

      expect(find('.bell-count')).toBeNull();
      expect(find('.bell')?.getAttribute('aria-label')).toBe('Notifications');
    });

    it('should stop at 99+', async () => {
      service.getUnreadCount.mockReturnValue(of({ count: 128 }));
      await render();

      expect(text('.bell-count')).toBe('99+');
    });

    it('should be hidden when it cannot be loaded, and asked again later', async () => {
      service.getUnreadCount.mockReturnValue(throwError(() => new Error('offline')));
      await render();
      expect(find('.bell-count')).toBeNull();

      service.getUnreadCount.mockReturnValue(of({ count: 2 }));
      await settle(30_000);

      expect(text('.bell-count')).toBe('2');
    });

    it('should no longer be asked once the bell is gone', async () => {
      await render();

      fixture.destroy();
      await vi.advanceTimersByTimeAsync(60_000);

      expect(service.getUnreadCount).toHaveBeenCalledTimes(1);
    });
  });

  describe('the list', () => {
    it('should open under the bell, and close when it is clicked again', async () => {
      await render();
      expect(find('.dropdown')).toBeNull();

      await open();
      expect(find('.dropdown')).not.toBeNull();
      expect(find('.bell')?.getAttribute('aria-expanded')).toBe('true');

      await open();
      expect(find('.dropdown')).toBeNull();
    });

    it('should show the type, species, name, area and date in the order of the backend', async () => {
      await render();
      await open();

      expect(items().map((item) => item.querySelector('.item-area')?.textContent)).toEqual([
        'Grigorescu, Cluj-Napoca',
        'Mănăștur, Cluj-Napoca',
      ]);
      expect(
        items()[0].querySelector('.item-title')?.textContent?.replace(/\s+/g, ' ').trim(),
      ).toBe('Lost dog · Bruno');
      expect(items()[1].querySelector('.item-title')?.textContent?.trim()).toBe('Found cat');
      expect(items()[0].querySelector('.item-date')?.textContent).toBe('26 Nov 2026, 10:05');
    });

    it('should mark the unread ones, which are bold', async () => {
      await render();
      await open();

      expect(items().map((item) => item.classList.contains('unread'))).toEqual([true, false]);
    });

    it('should say that it is loading', async () => {
      service.getAll.mockReturnValue(new Subject<AreaNotification[]>());
      await render();
      await open();

      expect(text('.dropdown-message')).toBe('Loading notifications...');
    });

    it('should link to the settings', async () => {
      await render();
      await open();

      expect(find('.settings-link')?.getAttribute('href')).toBe('/notifications/settings');
      expect(text('.settings-link')).toBe('Notification settings');
    });

    it('should show the message of the backend with a full stop', async () => {
      service.getAll.mockReturnValue(
        throwError(
          () =>
            new HttpErrorResponse({
              status: 401,
              error: { message: 'Authentication is required' },
            }),
        ),
      );
      await render();
      await open();

      expect(text('[role=alert]')).toBe('Authentication is required.');
    });

    it('should say so when the backend cannot be reached', async () => {
      service.getAll.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 0 })));
      await render();
      await open();

      expect(text('[role=alert]')).toBe('Could not load your notifications.');
    });

    it('should close on a click outside it and on Escape', async () => {
      await render();
      await open();
      document.body.click();
      await settle();
      expect(find('.dropdown')).toBeNull();

      await open();
      document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }));
      await settle();
      expect(find('.dropdown')).toBeNull();
    });

    it('should stay open on a click inside it', async () => {
      await render();
      await open();

      find('.dropdown-heading')!.click();
      await settle();

      expect(find('.dropdown')).not.toBeNull();
    });

    it('should close when another page is opened', async () => {
      await render();
      await open();

      await TestBed.inject(Router).navigateByUrl('/map');
      await settle();

      expect(find('.dropdown')).toBeNull();
    });
  });

  describe('an empty list', () => {
    beforeEach(() => service.getAll.mockReturnValue(of([])));

    it('should say so', async () => {
      await render();
      await open();

      expect(text('.dropdown-message.empty')).toBe('You have no notifications yet.');
      expect(text('.settings-link')).toBe('Notification settings');
      expect(find('.mark-all')).toBeNull();
    });

    it('should link to the settings when there is no area yet', async () => {
      service.getArea.mockReturnValue(of(null));
      await render();
      await open();

      expect(element.textContent).toContain(
        'Choose an area to hear about new announcements near you.',
      );
      expect(element.querySelectorAll('.settings-link')).toHaveLength(1);
      expect(text('.settings-link')).toBe('Choose your area');
      expect(find('.settings-link')?.getAttribute('href')).toBe('/notifications/settings');
    });

    it('should still say so when the area cannot be loaded', async () => {
      service.getArea.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 500 })));
      await render();
      await open();

      expect(text('.dropdown-message.empty')).toBe('You have no notifications yet.');
    });
  });

  describe('reading', () => {
    it('should mark a clicked notification as read and open the announcement', async () => {
      await render();
      await open();
      service.getUnreadCount.mockReturnValue(of({ count: 0 }));

      items()[0].click();
      await settle();

      expect(service.markAsRead).toHaveBeenCalledWith(8);
      expect(TestBed.inject(Router).url).toBe('/announcements/31');
      expect(find('.bell-count')).toBeNull();
      expect(find('.dropdown')).toBeNull();
    });

    it('should change the number before the backend answers', async () => {
      service.markAsRead.mockReturnValue(new Subject<void>());
      service.getUnreadCount.mockReturnValue(of({ count: 3 }));
      await render();
      await open();

      items()[0].click();
      await settle();

      expect(text('.bell-count')).toBe('2');
    });

    it('should ask for the real number when marking one fails', async () => {
      service.markAsRead.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 500 })));
      await render();
      await open();

      items()[0].click();
      await settle();

      expect(service.getUnreadCount).toHaveBeenCalledTimes(2);
      expect(text('.bell-count')).toBe('1');
    });

    it('should not mark a read notification again', async () => {
      await render();
      await open();

      items()[1].click();
      await settle();

      expect(service.markAsRead).not.toHaveBeenCalled();
      expect(TestBed.inject(Router).url).toBe('/announcements/30');
    });

    it('should mark all as read and change the number right away', async () => {
      service.markAllAsRead.mockReturnValue(new Subject<void>());
      await render();
      await open();

      find<HTMLButtonElement>('.mark-all')!.click();
      await settle();

      expect(service.markAllAsRead).toHaveBeenCalled();
      expect(find('.bell-count')).toBeNull();
      expect(element.querySelector('.item.unread')).toBeNull();
      expect(find('.mark-all')).toBeNull();
      expect(find('.dropdown')).not.toBeNull();
    });

    it('should show what is unread again when marking all fails', async () => {
      service.markAllAsRead.mockReturnValue(
        throwError(
          () => new HttpErrorResponse({ status: 500, error: { message: 'Server error' } }),
        ),
      );
      await render();
      await open();

      find<HTMLButtonElement>('.mark-all')!.click();
      await settle();

      expect(text('[role=alert]')).toBe('Could not mark your notifications as read.');
      expect(text('.bell-count')).toBe('1');
      expect(items()[0].classList).toContain('unread');
    });
  });
});
