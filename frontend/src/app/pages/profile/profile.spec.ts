import { provideHttpClient } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';

import { AnnouncementService } from '../../services/announcement.service';
import { AuthService } from '../../services/auth.service';
import { UserService } from '../../services/user.service';
import { Profile } from './profile';
import { HttpErrorResponse } from '@angular/common/http';

describe('Profile', () => {
  let fixture: ComponentFixture<Profile>;
  let compiled: HTMLElement;

  const currentUser = {
    id: 1,
    email: 'ana@safepaws.dev',
    displayName: 'Ana Pop',
  };

  const authMock = {
    user: vi.fn(() => currentUser),
    updateCurrentUser: vi.fn(),
  };

  const userServiceMock = {
    updateProfile: vi.fn(),
    changePassword: vi.fn(),
    getMyAnnouncements: vi.fn(),
  };

  const announcementServiceMock = {
    mainPhotoUrl: vi.fn(() => null),
  };

  beforeEach(async () => {
    vi.clearAllMocks();

    userServiceMock.getMyAnnouncements.mockReturnValue(of([]));
    userServiceMock.updateProfile.mockReturnValue(of({ ...currentUser, displayName: 'Ana Maria' }));
    userServiceMock.changePassword.mockReturnValue(of(void 0));

    await TestBed.configureTestingModule({
      imports: [Profile],
      providers: [
        provideHttpClient(),
        provideRouter([]),
        { provide: AuthService, useValue: authMock },
        { provide: UserService, useValue: userServiceMock },
        {
          provide: AnnouncementService,
          useValue: announcementServiceMock,
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(Profile);
    compiled = fixture.nativeElement as HTMLElement;

    fixture.detectChanges();
  });

  function setInputValue(selector: string, value: string): void {
    const input = compiled.querySelector(selector) as HTMLInputElement;

    input.value = value;
    input.dispatchEvent(new Event('input'));
    fixture.detectChanges();
  }

  it('should create the component', () => {
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('should display the current email as read-only', () => {
    const email = compiled.querySelector('#profile-email') as HTMLInputElement;

    expect(email.value).toBe('ana@safepaws.dev');
    expect(email.readOnly).toBe(true);
  });

  it('should display the current display name', () => {
    const displayName = compiled.querySelector('#display-name') as HTMLInputElement;

    expect(displayName.value).toBe('Ana Pop');
  });

  it('should show the empty announcements state', () => {
    expect(compiled.textContent).toContain('You have no announcements yet.');

    expect(compiled.textContent).toContain('Create your first announcement');
  });

  it('should not update the profile when the display name is too short', () => {
    setInputValue('#display-name', 'A');

    const form = compiled.querySelector('form') as HTMLFormElement;

    form.dispatchEvent(new Event('submit'));
    fixture.detectChanges();

    expect(userServiceMock.updateProfile).not.toHaveBeenCalled();
    expect(compiled.textContent).toContain('Display name must be between 2 and 50 characters.');
  });

  it('should not update the profile when the display name is too long', () => {
    setInputValue('#display-name', 'A'.repeat(51));

    const form = compiled.querySelector('form') as HTMLFormElement;

    form.dispatchEvent(new Event('submit'));
    fixture.detectChanges();

    expect(userServiceMock.updateProfile).not.toHaveBeenCalled();
  });

  it('should update the display name and refresh the current user', () => {
    setInputValue('#display-name', 'Ana Maria');

    const form = compiled.querySelector('form') as HTMLFormElement;

    form.dispatchEvent(new Event('submit'));
    fixture.detectChanges();

    expect(userServiceMock.updateProfile).toHaveBeenCalledWith({
      displayName: 'Ana Maria',
    });

    expect(authMock.updateCurrentUser).toHaveBeenCalledWith({
      ...currentUser,
      displayName: 'Ana Maria',
    });

    expect(compiled.textContent).toContain('Name updated.');
  });

  it('should not change the password when the confirmation does not match', () => {
    setInputValue('#current-password', 'OldPassword1!');
    setInputValue('#new-password', 'NewPassword1!');
    setInputValue('#confirm-password', 'DifferentPassword1!');

    const forms = compiled.querySelectorAll('form');
    const passwordForm = forms[1] as HTMLFormElement;

    passwordForm.dispatchEvent(new Event('submit'));
    fixture.detectChanges();

    expect(userServiceMock.changePassword).not.toHaveBeenCalled();
    expect(compiled.textContent).toContain('The passwords do not match.');
  });

  it('should not change the password when the new one breaks the rules', () => {
    setInputValue('#current-password', 'OldPassword1!');
    setInputValue('#new-password', 'password');
    setInputValue('#confirm-password', 'password');

    const forms = compiled.querySelectorAll('form');
    const passwordForm = forms[1] as HTMLFormElement;

    passwordForm.dispatchEvent(new Event('submit'));
    fixture.detectChanges();

    expect(userServiceMock.changePassword).not.toHaveBeenCalled();
    expect(compiled.textContent).toContain('Your password does not meet all the requirements.');
  });

  it('should change the password and clear the form on success', () => {
    setInputValue('#current-password', 'OldPassword1!');
    setInputValue('#new-password', 'NewPassword1!');
    setInputValue('#confirm-password', 'NewPassword1!');

    const forms = compiled.querySelectorAll('form');
    const passwordForm = forms[1] as HTMLFormElement;

    passwordForm.dispatchEvent(new Event('submit'));
    fixture.detectChanges();

    expect(userServiceMock.changePassword).toHaveBeenCalledWith({
      currentPassword: 'OldPassword1!',
      newPassword: 'NewPassword1!',
    });

    expect(compiled.textContent).toContain('Password changed.');

    expect((compiled.querySelector('#current-password') as HTMLInputElement).value).toBe('');

    expect((compiled.querySelector('#new-password') as HTMLInputElement).value).toBe('');

    expect((compiled.querySelector('#confirm-password') as HTMLInputElement).value).toBe('');
  });

  it('should display an error when the profile update fails', () => {
    userServiceMock.updateProfile.mockReturnValue(
      throwError(
        () =>
          new HttpErrorResponse({
            status: 500,
            error: {
              message: 'Profile update failed',
            },
          }),
      ),
    );

    setInputValue('#display-name', 'Ana Maria');

    const form = compiled.querySelector('form') as HTMLFormElement;
    form.dispatchEvent(new Event('submit'));
    fixture.detectChanges();

    expect(compiled.textContent).toContain('Could not update your details.');
  });

  it('should display an error when changing the password fails', () => {
    userServiceMock.changePassword.mockReturnValue(
      throwError(
        () =>
          new HttpErrorResponse({
            status: 400,
            error: {
              message: 'Password change failed',
            },
          }),
      ),
    );

    setInputValue('#current-password', 'OldPassword1!');
    setInputValue('#new-password', 'NewPassword1!');
    setInputValue('#confirm-password', 'NewPassword1!');

    const forms = compiled.querySelectorAll('form');
    const passwordForm = forms[1] as HTMLFormElement;

    passwordForm.dispatchEvent(new Event('submit'));
    fixture.detectChanges();

    expect(compiled.textContent).toContain('Password change failed.');
  });
});
