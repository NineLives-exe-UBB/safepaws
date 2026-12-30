import { Component, ElementRef, effect, inject, signal, viewChild } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {
  IsActiveMatchOptions,
  NavigationStart,
  Router,
  RouterLink,
  RouterLinkActive,
} from '@angular/router';
import { catchError, filter, merge, of, switchMap, timer } from 'rxjs';

import { AuthService } from '../../services/auth.service';
import { MessageService } from '../../services/message.service';
import { NotificationBell } from '../notification-bell/notification-bell';

@Component({
  selector: 'app-header',
  imports: [NotificationBell, RouterLink, RouterLinkActive],
  templateUrl: './header.html',
  styleUrl: './header.css',
  host: {
    '(document:click)': 'closeMenuOnOutsideClick($event)',
    '(document:keydown.escape)': 'closeMenu()',
  },
})
export class Header {
  protected readonly authService = inject(AuthService);

  private readonly router = inject(Router);
  private readonly messageService = inject(MessageService);

  /** The user name and the menu under it; only there while logged in. */
  private readonly account = viewChild<ElementRef<HTMLElement>>('account');

  protected readonly unreadCount = signal(0);
  protected readonly isMenuOpen = signal(false);

  protected readonly listLinkOptions: IsActiveMatchOptions = {
    paths: 'exact',
    queryParams: 'ignored',
    fragment: 'ignored',
    matrixParams: 'ignored',
  };

  constructor() {
    effect((onCleanup) => {
      if (!this.authService.isLoggedIn()) {
        this.unreadCount.set(0);
        return;
      }

      const subscription = merge(timer(0, 30000), this.messageService.conversationOpened$)
        .pipe(
          switchMap(() =>
            this.messageService.getUnreadCount().pipe(catchError(() => of({ count: 0 }))),
          ),
        )
        .subscribe((response) => {
          this.unreadCount.set(response.count);
        });

      onCleanup(() => subscription.unsubscribe());
    });

    this.router.events
      .pipe(
        filter((event) => event instanceof NavigationStart),
        takeUntilDestroyed(),
      )
      .subscribe(() => this.closeMenu());
  }

  protected toggleMenu(): void {
    this.isMenuOpen.update((open) => !open);
  }

  protected closeMenu(): void {
    this.isMenuOpen.set(false);
  }

  protected closeMenuOnOutsideClick(event: Event): void {
    const account = this.account()?.nativeElement;

    // the path is taken when the click happens, so it also works for a button that then disappears
    if (!account || !event.composedPath().includes(account)) {
      this.closeMenu();
    }
  }

  protected logout(): void {
    this.closeMenu();
    this.authService.logout();
    this.router.navigate(['/announcements']);
  }
}
