import { DatePipe } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import {
  AbstractControl,
  FormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  ValidatorFn,
  Validators,
} from '@angular/forms';
import { RouterLink } from '@angular/router';

import { AnnouncementSummary } from '../../models/announcement.model';
import { STATUS_LABELS, TYPE_LABELS } from '../../models/announcement-filters.model';
import { AuthService } from '../../services/auth.service';
import { AnnouncementService } from '../../services/announcement.service';
import { UserService } from '../../services/user.service';
import { DATE_FORMAT } from '../../shared/date-format';
import { backendErrorMessage, withFullStop } from '../../shared/messages';

type LoadState = 'loading' | 'loaded' | 'error';

const passwordsMatch: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
  const newPassword = control.get('newPassword')?.value;
  const confirmPassword = control.get('confirmPassword')?.value;

  if (!confirmPassword) {
    return null;
  }

  return newPassword === confirmPassword ? null : { passwordsMismatch: true };
};

@Component({
  selector: 'app-profile',
  imports: [ReactiveFormsModule, RouterLink, DatePipe],
  templateUrl: './profile.html',
  styleUrl: './profile.css',
})
export class Profile implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly userService = inject(UserService);
  private readonly announcementService = inject(AnnouncementService);

  protected readonly dateFormat = DATE_FORMAT;
  protected readonly typeLabels = TYPE_LABELS;
  protected readonly statusLabels = STATUS_LABELS;

  protected readonly announcements = signal<AnnouncementSummary[]>([]);
  protected readonly announcementsState = signal<LoadState>('loading');
  protected readonly announcementsError = signal('');

  protected readonly profileMessage = signal('');
  protected readonly profileError = signal('');
  protected readonly passwordMessage = signal('');
  protected readonly passwordError = signal('');

  protected readonly savingProfile = signal(false);
  protected readonly changingPassword = signal(false);

  protected readonly profileForm = this.fb.nonNullable.group({
    displayName: [
      this.auth.user()?.displayName ?? '',
      [Validators.required, Validators.minLength(2), Validators.maxLength(50)],
    ],
  });

  protected readonly passwordForm = this.fb.nonNullable.group(
    {
      currentPassword: ['', Validators.required],
      newPassword: ['', [Validators.required, Validators.minLength(8)]],
      confirmPassword: ['', Validators.required],
    },
    { validators: passwordsMatch },
  );

  ngOnInit(): void {
    this.loadAnnouncements();
  }

  protected get email(): string {
    return this.auth.user()?.email ?? '';
  }

  protected loadAnnouncements(): void {
    this.announcementsState.set('loading');
    this.announcementsError.set('');

    this.userService.getMyAnnouncements().subscribe({
      next: (announcements) => {
        this.announcements.set(announcements);
        this.announcementsState.set('loaded');
      },
      error: (error: unknown) => {
        this.announcementsError.set(
          backendErrorMessage(error, 'Could not load your announcements.'),
        );
        this.announcementsState.set('error');
      },
    });
  }

  protected photoUrl(announcement: AnnouncementSummary): string | null {
    return this.announcementService.mainPhotoUrl(announcement.photos);
  }

  protected announcementTitle(announcement: AnnouncementSummary): string {
    const type = this.typeLabels[announcement.type];
    const petName = announcement.petName?.trim();

    return petName ? `${type}: ${petName}` : `${type} ${announcement.species.toLowerCase()}`;
  }

  protected saveProfile(): void {
    this.profileMessage.set('');
    this.profileError.set('');

    if (this.profileForm.invalid || this.savingProfile()) {
      this.profileForm.markAllAsTouched();
      return;
    }

    const displayName = this.profileForm.controls.displayName.value.trim();

    if (displayName.length < 2 || displayName.length > 50) {
      this.profileForm.controls.displayName.setErrors({ length: true });
      return;
    }

    this.savingProfile.set(true);

    this.userService.updateProfile({ displayName }).subscribe({
      next: (updatedUser) => {
        this.auth.updateCurrentUser(updatedUser);
        this.profileForm.controls.displayName.setValue(updatedUser.displayName);
        this.profileMessage.set('Name updated.');
        this.savingProfile.set(false);
      },
      error: (error: unknown) => {
        this.profileError.set(backendErrorMessage(error, 'Could not update your details.'));
        this.savingProfile.set(false);
      },
    });
  }

  protected changePassword(): void {
    this.passwordMessage.set('');
    this.passwordError.set('');

    if (this.passwordForm.invalid || this.changingPassword()) {
      this.passwordForm.markAllAsTouched();
      return;
    }

    const { currentPassword, newPassword, confirmPassword } = this.passwordForm.getRawValue();

    if (newPassword !== confirmPassword) {
      this.passwordForm.setErrors({ passwordsMismatch: true });
      return;
    }

    this.changingPassword.set(true);

    this.userService.changePassword({ currentPassword, newPassword }).subscribe({
      next: () => {
        this.passwordForm.reset();
        this.passwordMessage.set('Password changed.');
        this.changingPassword.set(false);
      },
      error: (error: unknown) => {
        this.passwordError.set(backendErrorMessage(error, 'Could not change your password.'));
        this.changingPassword.set(false);
      },
    });
  }

  protected retryAnnouncements(): void {
    this.loadAnnouncements();
  }

  protected readonly withFullStop = withFullStop;
}
