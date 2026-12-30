import { Component, signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { Observable, Subject, of, throwError } from 'rxjs';

import { AuthService } from '../../services/auth.service';
import { MessageService } from '../../services/message.service';
import { NotificationService } from '../../services/notification.service';
import { Header } from './header';

@Component({ template: '' })
class Page {}

describe('Header', () => {
  let fixture: ComponentFixture<Header>;
  let compiled: HTMLElement;

  const loggedIn = signal(false);

  const currentUser = signal<{
    id: number;
    email: string;
    displayName: string;
  } | null>(null);

  const authMock = {
    isLoggedIn: loggedIn,
    user: currentUser,
    logout: () => {
      loggedIn.set(false);
      currentUser.set(null);
    },
  };

  const conversationOpened = new Subject<void>();

  const messageServiceMock = {
    getUnreadCount: vi.fn((): Observable<{ count: number }> => of({ count: 0 })),
    conversationOpened$: conversationOpened.asObservable(),
  };

  async function logIn(): Promise<void> {
    loggedIn.set(true);
    currentUser.set({ id: 1, email: 'test@example.com', displayName: 'Test User' });
    fixture.detectChanges();
    // the unread count is asked for by a timer, which starts right after the login
    await new Promise((resolve) => setTimeout(resolve));
    fixture.detectChanges();
  }

  beforeEach(async () => {
    messageServiceMock.getUnreadCount.mockReset();
    messageServiceMock.getUnreadCount.mockReturnValue(of({ count: 0 }));
    loggedIn.set(false);
    currentUser.set(null);

    await TestBed.configureTestingModule({
      imports: [Header],
      providers: [
        provideRouter([
          { path: 'announcements/new', component: Page },
          { path: 'announcements', component: Page },
          { path: 'map', component: Page },
          { path: 'about', component: Page },
          { path: 'messages', component: Page },
          { path: 'login', component: Page },
          { path: 'register', component: Page },
        ]),
        {
          provide: AuthService,
          useValue: authMock,
        },
        {
          provide: MessageService,
          useValue: messageServiceMock,
        },
        {
          provide: NotificationService,
          useValue: { getUnreadCount: () => of({ count: 2 }) },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(Header);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    compiled = fixture.nativeElement as HTMLElement;
  });

  it('should show the SafePaws brand', () => {
    expect(compiled.querySelector('.brand')?.textContent).toContain('SafePaws');
  });

  it('should show login and register links when logged out', () => {
    const hrefs = Array.from(compiled.querySelectorAll('.nav a')).map((link) =>
      link.getAttribute('href'),
    );

    expect(hrefs).toEqual(['/announcements', '/map', '/login', '/register']);
  });

  it('should show the Messages link when logged in', () => {
    loggedIn.set(true);
    currentUser.set({
      id: 1,
      email: 'test@example.com',
      displayName: 'Test User',
    });

    fixture.detectChanges();

    const hrefs = Array.from(compiled.querySelectorAll('.nav a')).map((link) =>
      link.getAttribute('href'),
    );

    expect(hrefs).toContain('/messages');
    expect(hrefs).toContain('/announcements/new');
    expect(hrefs).not.toContain('/login');
    expect(hrefs).not.toContain('/register');
  });

  it('should show the user name when logged in', () => {
    loggedIn.set(true);
    currentUser.set({
      id: 1,
      email: 'test@example.com',
      displayName: 'Test User',
    });

    fixture.detectChanges();

    expect(compiled.querySelector('.user-name')?.textContent).toContain('Test User');
  });

  it('should not show the unread counter when the count is zero', () => {
    loggedIn.set(true);
    currentUser.set({
      id: 1,
      email: 'test@example.com',
      displayName: 'Test User',
    });

    fixture.detectChanges();

    expect(compiled.querySelector('.unread-count')).toBeNull();
  });

  async function activeLinks(url: string): Promise<(string | null)[]> {
    await TestBed.inject(Router).navigateByUrl(url);
    await fixture.whenStable();
    fixture.detectChanges();

    return Array.from(compiled.querySelectorAll('.nav a.active')).map((link) =>
      link.getAttribute('href'),
    );
  }

  it('should highlight the list link on the list page', async () => {
    expect(await activeLinks('/announcements')).toEqual(['/announcements']);
  });

  it('should keep the list link highlighted when filters are in the URL', async () => {
    expect(await activeLinks('/announcements?species=CAT&color=grey')).toEqual(['/announcements']);
  });

  it('should highlight only the form link on the form page', async () => {
    loggedIn.set(true);
    currentUser.set({
      id: 1,
      email: 'test@example.com',
      displayName: 'Test User',
    });

    fixture.detectChanges();

    expect(await activeLinks('/announcements/new')).toEqual(['/announcements/new']);
  });

  it('should highlight only the map link on the map page', async () => {
    expect(await activeLinks('/map')).toEqual(['/map']);
  });

  it('should highlight the Messages link on the messages page', async () => {
    loggedIn.set(true);
    currentUser.set({
      id: 1,
      email: 'test@example.com',
      displayName: 'Test User',
    });

    fixture.detectChanges();

    expect(await activeLinks('/messages')).toEqual(['/messages']);
  });

  it('should show how many messages are unread', async () => {
    messageServiceMock.getUnreadCount.mockReturnValue(of({ count: 3 }));

    await logIn();

    expect(compiled.querySelector('.unread-count')?.textContent?.trim()).toBe('3');
  });

  it('should hide the unread counter when it cannot be loaded', async () => {
    messageServiceMock.getUnreadCount.mockReturnValue(throwError(() => new Error('offline')));

    await logIn();

    expect(compiled.querySelector('.unread-count')).toBeNull();
  });

  it('should update the unread counter right after a conversation is opened', async () => {
    messageServiceMock.getUnreadCount.mockReturnValue(of({ count: 3 }));
    await logIn();

    messageServiceMock.getUnreadCount.mockReturnValue(of({ count: 1 }));
    conversationOpened.next();
    fixture.detectChanges();

    expect(compiled.querySelector('.unread-count')?.textContent?.trim()).toBe('1');
  });

  it('should show the bell next to Messages when logged in', async () => {
    await logIn();

    const bell = compiled.querySelector('app-notification-bell');

    expect(bell?.previousElementSibling?.getAttribute('href')).toBe('/messages');
    expect(bell?.querySelector('.bell-count')?.textContent?.trim()).toBe('2');
  });

  it('should hide the bell when logged out', async () => {
    expect(compiled.querySelector('app-notification-bell')).toBeNull();

    await logIn();
    loggedIn.set(false);
    fixture.detectChanges();

    expect(compiled.querySelector('app-notification-bell')).toBeNull();
  });

  function openMenu(): void {
    compiled.querySelector<HTMLButtonElement>('.account-button')!.click();
    fixture.detectChanges();
  }

  it('should keep Profile and Log out in a closed menu under the user name', async () => {
    await logIn();

    const button = compiled.querySelector('.account-button');

    expect(button?.textContent).toContain('Test User');
    expect(button?.getAttribute('aria-expanded')).toBe('false');
    expect(compiled.querySelector('.menu')).toBeNull();
  });

  it('should open the menu with Profile and Log out', async () => {
    await logIn();

    openMenu();

    expect(compiled.querySelector('.account-button')?.getAttribute('aria-expanded')).toBe('true');
    expect(compiled.querySelector('.menu a')?.getAttribute('href')).toBe('/profile');
    expect(compiled.querySelector('.menu .logout-button')?.textContent).toContain('Log out');
  });

  it('should close the menu when the user name is clicked again', async () => {
    await logIn();
    openMenu();

    openMenu();

    expect(compiled.querySelector('.menu')).toBeNull();
  });

  it('should close the menu with Escape', async () => {
    await logIn();
    openMenu();

    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }));
    fixture.detectChanges();

    expect(compiled.querySelector('.menu')).toBeNull();
  });

  it('should close the menu on a click outside it', async () => {
    await logIn();
    openMenu();

    compiled
      .querySelector<HTMLElement>('.brand')!
      .dispatchEvent(new MouseEvent('click', { bubbles: true }));
    fixture.detectChanges();

    expect(compiled.querySelector('.menu')).toBeNull();
  });

  it('should close the menu when another page opens', async () => {
    await logIn();
    openMenu();

    await TestBed.inject(Router).navigateByUrl('/map');
    await fixture.whenStable();
    fixture.detectChanges();

    expect(compiled.querySelector('.menu')).toBeNull();
  });

  it('should log out and go to the announcements', async () => {
    await logIn();
    const router = TestBed.inject(Router);
    const navigate = vi.spyOn(router, 'navigate');
    openMenu();

    compiled.querySelector<HTMLButtonElement>('.logout-button')!.click();
    fixture.detectChanges();

    expect(loggedIn()).toBe(false);
    expect(navigate).toHaveBeenCalledWith(['/announcements']);
    expect(compiled.querySelector('.account')).toBeNull();
  });

  it('should not show the user name and Log out when logged out', () => {
    expect(compiled.querySelector('.account')).toBeNull();
  });
});
