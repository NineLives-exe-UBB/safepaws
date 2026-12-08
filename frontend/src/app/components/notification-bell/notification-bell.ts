import { DatePipe } from '@angular/common';
import { Component, ElementRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NavigationStart, Router, RouterLink } from '@angular/router';
import { catchError, filter, merge, of, Subject, switchMap, timer } from 'rxjs';

import { TYPE_LABELS } from '../../models/announcement-filters.model';
import { SPECIES_LABELS } from '../../models/announcement.model';
import { AreaNotification } from '../../models/notification.model';
import { NotificationService } from '../../services/notification.service';
import { DATE_FORMAT } from '../../shared/date-format';
import { backendErrorMessage } from '../../shared/messages';

/** How often the number on the bell is asked for (ADR 015). */
const POLL_INTERVAL_MS = 30_000;

type ListState = 'loading' | 'loaded' | 'error';

/** The bell of the header, with the list of notifications under it. Only for a logged-in user. */
@Component({
  selector: 'app-notification-bell',
  imports: [DatePipe, RouterLink],
  templateUrl: './notification-bell.html',
  styleUrl: './notification-bell.css',
  host: {
    '(document:click)': 'closeOnOutsideClick($event)',
    '(document:keydown.escape)': 'close()',
  },
})
export class NotificationBell {
  private readonly notificationService = inject(NotificationService);
  private readonly element = inject<ElementRef<HTMLElement>>(ElementRef);

  protected readonly dateFormat = DATE_FORMAT;

  protected readonly unreadCount = signal(0);
  protected readonly isOpen = signal(false);
  protected readonly state = signal<ListState>('loading');
  protected readonly notifications = signal<AreaNotification[]>([]);
  protected readonly errorMessage = signal('');

  /** True only when the list is empty and the user has no area, so none can ever arrive. */
  protected readonly noArea = signal(false);

  /** Asks for the number again, and drops an answer that is still on its way. */
  private readonly refresh = new Subject<void>();

  /** Loads the list; a new request replaces the one before it. */
  private readonly load = new Subject<void>();

  constructor() {
    merge(timer(0, POLL_INTERVAL_MS), this.refresh)
      .pipe(
        switchMap(() =>
          this.notificationService.getUnreadCount().pipe(catchError(() => of({ count: 0 }))),
        ),
        takeUntilDestroyed(),
      )
      .subscribe(({ count }) => this.unreadCount.set(count));

    this.load
      .pipe(
        switchMap(() =>
          this.notificationService.getAll().pipe(
            catchError((error: unknown) => {
              this.errorMessage.set(
                backendErrorMessage(error, 'Could not load your notifications.'),
              );
              this.state.set('error');
              return of(null);
            }),
          ),
        ),
        takeUntilDestroyed(),
      )
      .subscribe((notifications) => {
        if (notifications) {
          this.show(notifications);
        }
      });

    inject(Router)
      .events.pipe(
        filter((event) => event instanceof NavigationStart),
        takeUntilDestroyed(),
      )
      .subscribe(() => this.close());
  }

  protected toggle(): void {
    if (this.isOpen()) {
      this.close();
      return;
    }

    this.isOpen.set(true);
    this.state.set('loading');
    this.errorMessage.set('');
    this.noArea.set(false);
    this.load.next();
  }

  protected close(): void {
    this.isOpen.set(false);
  }

  protected closeOnOutsideClick(event: Event): void {
    // the path is taken when the click happens, so it also works for a button that then disappears
    if (!event.composedPath().includes(this.element.nativeElement)) {
      this.close();
    }
  }

  protected title(notification: AreaNotification): string {
    const { type, species } = notification.announcement;

    return `${TYPE_LABELS[type]} ${SPECIES_LABELS[species].toLowerCase()}`;
  }

  protected hasUnread(): boolean {
    return (
      this.unreadCount() > 0 || this.notifications().some((notification) => !notification.read)
    );
  }

  /** The link of the notification opens the announcement; this marks it as read. */
  protected markAsRead(notification: AreaNotification): void {
    this.close();

    if (notification.read) {
      return;
    }

    this.notifications.update((notifications) =>
      notifications.map((item) => (item.id === notification.id ? { ...item, read: true } : item)),
    );
    this.unreadCount.update((count) => Math.max(count - 1, 0));

    this.notificationService.markAsRead(notification.id).subscribe({
      next: () => this.refresh.next(),
      error: () => this.refresh.next(),
    });
  }

  protected markAllAsRead(): void {
    this.errorMessage.set('');
    this.notifications.update((notifications) =>
      notifications.map((item) => ({ ...item, read: true })),
    );
    this.unreadCount.set(0);

    this.notificationService.markAllAsRead().subscribe({
      next: () => this.refresh.next(),
      error: (error: unknown) => {
        this.errorMessage.set(
          backendErrorMessage(error, 'Could not mark your notifications as read.'),
        );
        // show what is really unread
        this.refresh.next();
        this.load.next();
      },
    });
  }

  private show(notifications: AreaNotification[]): void {
    this.notifications.set(notifications);

    if (notifications.length > 0) {
      this.state.set('loaded');
      return;
    }

    // wait for the area, so the empty list does not change under the user
    this.notificationService.getArea().subscribe({
      next: (area) => {
        this.noArea.set(area === null);
        this.state.set('loaded');
      },
      error: () => this.state.set('loaded'),
    });
  }
}
