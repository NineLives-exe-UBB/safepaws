import { DatePipe } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';

import { TYPE_LABELS } from '../../models/announcement-filters.model';
import { AreaNotification } from '../../models/notification.model';
import { NotificationService } from '../../services/notification.service';
import { DATE_FORMAT } from '../../shared/date-format';
import { backendErrorMessage } from '../../shared/messages';

type NotificationFilter = 'all' | 'unread';
type LoadState = 'loading' | 'loaded' | 'error';

@Component({
  selector: 'app-notifications',
  imports: [DatePipe, RouterLink],
  templateUrl: './notifications.html',
  styleUrl: './notifications.css',
})
export class Notifications implements OnInit {
  private readonly notificationService = inject(NotificationService);
  private readonly router = inject(Router);

  protected readonly dateFormat = DATE_FORMAT;
  protected readonly typeLabels = TYPE_LABELS;

  protected readonly notifications = signal<AreaNotification[]>([]);
  protected readonly filter = signal<NotificationFilter>('all');
  protected readonly state = signal<LoadState>('loading');
  protected readonly errorMessage = signal('');

  ngOnInit(): void {
    this.loadNotifications();
  }

  protected loadNotifications(): void {
    this.state.set('loading');
    this.errorMessage.set('');

    this.notificationService.getAll().subscribe({
      next: (notifications) => {
        const newestFirst = [...notifications].sort(
          (a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime(),
        );

        this.notifications.set(newestFirst);
        this.state.set('loaded');
      },
      error: (error: unknown) => {
        this.errorMessage.set(backendErrorMessage(error, 'Could not load your notifications.'));
        this.state.set('error');
      },
    });
  }

  protected setFilter(filter: NotificationFilter): void {
    this.filter.set(filter);
  }

  protected visibleNotifications(): AreaNotification[] {
    const items = this.notifications();

    if (this.filter() === 'unread') {
      return items.filter((notification) => !notification.read);
    }

    return items;
  }

  protected title(notification: AreaNotification): string {
    const { type, species, petName } = notification.announcement;
    const label = TYPE_LABELS[type];
    const subject = petName?.trim() || species.toLowerCase();

    return `${label} ${subject}`;
  }

  protected openNotification(notification: AreaNotification): void {
    if (notification.read) {
      void this.router.navigate(['/announcements', notification.announcement.id]);
      return;
    }

    // Optimistic update: the notification becomes read immediately in the UI.
    this.notifications.update((items) =>
      items.map((item) => (item.id === notification.id ? { ...item, read: true } : item)),
    );

    this.notificationService.markAsRead(notification.id).subscribe({
      next: () => {
        void this.router.navigate(['/announcements', notification.announcement.id]);
      },
      error: (error: unknown) => {
        this.errorMessage.set(
          backendErrorMessage(error, 'Could not mark the notification as read.'),
        );

        // Still open the announcement, as the user requested to follow the notification.
        void this.router.navigate(['/announcements', notification.announcement.id]);
      },
    });
  }

  protected retry(): void {
    this.loadNotifications();
  }
}
