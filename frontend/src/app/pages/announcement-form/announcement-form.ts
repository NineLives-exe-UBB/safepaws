import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import {
  AbstractControl,
  FormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { map } from 'rxjs';

import { MapView } from '../../components/map/map';
import { AnnouncementRequest, Species } from '../../models/announcement.model';
import { Coordinates, MapPin } from '../../models/map.model';
import { MAX_PHOTO_SIZE_BYTES, MAX_PHOTOS, PHOTO_TYPES } from '../../models/photo.model';
import { AnnouncementService } from '../../services/announcement.service';
import { AuthService } from '../../services/auth.service';
import { LocationService } from '../../services/location.service';
import { toDateTimeInputValue } from '../../shared/date-format';
import { showFieldErrors } from '../../shared/messages';
import { routeId } from '../../shared/route-id';

/** Long enough to read the success message before the details page opens. */
const REDIRECT_DELAY_MS = 1500;

const MAX_REWARD_LEI = 10_000;

function notInFutureValidator(control: AbstractControl): ValidationErrors | null {
  return control.value && new Date(control.value).getTime() > Date.now()
    ? { futureDate: true }
    : null;
}

/** Optional, a whole number of lei. A found animal has no reward, so nothing is checked then. */
function rewardValidator(control: AbstractControl): ValidationErrors | null {
  const value: string = control.value?.trim() ?? '';

  if (!value || control.parent?.get('type')?.value !== 'LOST') {
    return null;
  }

  const reward = Number(value);

  return /^\d+$/.test(value) && reward >= 1 && reward <= MAX_REWARD_LEI ? null : { reward: true };
}

/** Creating an announcement, or editing one on /announcements/:id/edit, with its photos. */
@Component({
  selector: 'app-announcement-form',
  imports: [MapView, ReactiveFormsModule, RouterLink],
  templateUrl: './announcement-form.html',
  styleUrl: './announcement-form.css',
})
export class AnnouncementForm implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly announcementService = inject(AnnouncementService);
  private readonly authService = inject(AuthService);
  private readonly locationService = inject(LocationService);
  private readonly router = inject(Router);

  /** Set on /announcements/:id/edit: the form loads that announcement and saves with PUT. */
  protected readonly editId = routeId(inject(ActivatedRoute));
  protected readonly maxPhotos = MAX_PHOTOS;
  /** The latest date the picker offers: now, in the user's local time. */
  protected readonly maxEventDate = toDateTimeInputValue(new Date());

  protected readonly loadingAnnouncement = signal(false);
  /** Photos the announcement already has; the backend keeps its main photo when more are added. */
  protected readonly existingPhotoCount = signal(0);
  protected readonly selectedFiles = signal<File[]>([]);
  protected readonly previewUrls = signal<string[]>([]);
  protected readonly submitting = signal(false);
  protected readonly successMessage = signal('');
  protected readonly errorMessage = signal('');
  protected readonly mapCenter = signal<Coordinates | null>(null);
  protected readonly selectedLocation = signal<Coordinates | null>(null);

  protected readonly form = this.fb.group({
    type: ['LOST' as 'LOST' | 'FOUND', Validators.required],
    species: ['' as Species | '', Validators.required],
    petName: ['', [Validators.maxLength(50)]],
    breed: ['', [Validators.maxLength(100)]],
    color: ['', [Validators.maxLength(100)]],
    distinctiveMarks: ['', Validators.maxLength(500)],
    eventDate: ['', [Validators.required, notInFutureValidator]],
    latitude: [
      null as number | null,
      [Validators.required, Validators.min(-90), Validators.max(90)],
    ],
    longitude: [
      null as number | null,
      [Validators.required, Validators.min(-180), Validators.max(180)],
    ],
    area: ['', [Validators.required, Validators.maxLength(150), Validators.pattern(/\S/)]],
    contactName: ['', [Validators.required, Validators.maxLength(100), Validators.pattern(/\S/)]],
    contactPhone: ['', [Validators.maxLength(20), Validators.pattern(/^(\+?[0-9]{7,15})?$/)]],
    reward: ['', rewardValidator],
  });

  private readonly selectedType = toSignal(this.form.controls.type.valueChanges, {
    initialValue: this.form.controls.type.value,
  });

  /** The form as it was loaded on the edit page; null on the create page. */
  private readonly loadedValue = signal<string | null>(null);

  private readonly currentValue = toSignal(
    this.form.valueChanges.pipe(map(() => JSON.stringify(this.form.getRawValue()))),
    { initialValue: '' },
  );

  /**
   * On the edit page there is nothing to save until a field differs from what was loaded or a
   * photo is added; changing a field back counts as no change.
   */
  protected readonly hasChanges = computed(
    () =>
      this.loadedValue() === null ||
      this.selectedFiles().length > 0 ||
      this.currentValue() !== this.loadedValue(),
  );

  protected readonly locationPins = computed<MapPin[]>(() => {
    const location = this.selectedLocation();
    if (!location) {
      return [];
    }
    return [{ ...location, type: this.selectedType() ?? 'LOST', label: 'Selected location' }];
  });

  /** Set once the announcement is saved: submitting again then only retries the photos. */
  protected createdAnnouncementId?: number;
  private redirectTimeout?: ReturnType<typeof setTimeout>;

  constructor() {
    this.form.controls.type.valueChanges
      .pipe(takeUntilDestroyed())
      .subscribe(() => this.form.controls.reward.updateValueAndValidity());

    inject(DestroyRef).onDestroy(() => {
      this.clearPreviews();
      clearTimeout(this.redirectTimeout);
    });
  }

  ngOnInit(): void {
    if (this.editId !== undefined) {
      this.loadAnnouncement(this.editId);
      return;
    }

    const displayName = this.authService.user()?.displayName;

    if (displayName && !this.form.controls.contactName.value) {
      this.form.controls.contactName.setValue(displayName);
    }

    this.locationService.getCurrentLocation().then((location) => {
      if (location) {
        this.mapCenter.set(location);
      }
    });
  }

  protected onLocationSelected(location: Coordinates): void {
    if (this.submitting()) {
      return;
    }

    this.selectedLocation.set(location);

    this.form.controls.latitude.setValue(location.latitude);
    this.form.controls.longitude.setValue(location.longitude);

    this.form.controls.latitude.markAsTouched();
    this.form.controls.longitude.markAsTouched();

    this.form.controls.latitude.markAsDirty();
    this.form.controls.longitude.markAsDirty();
  }

  protected onFilesSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const files = Array.from(input.files ?? []);

    const validFiles: File[] = [];
    const errors: string[] = [];
    const photosSoFar = this.existingPhotoCount() + this.selectedFiles().length;

    for (const file of files) {
      if (!PHOTO_TYPES.includes(file.type)) {
        errors.push(`${file.name}: only JPG and PNG images are allowed.`);
        continue;
      }

      if (file.size > MAX_PHOTO_SIZE_BYTES) {
        errors.push(`${file.name}: the maximum file size is 5 MB.`);
        continue;
      }

      const alreadySelected = [...this.selectedFiles(), ...validFiles].some(
        (existing) =>
          existing.name === file.name &&
          existing.size === file.size &&
          existing.lastModified === file.lastModified,
      );

      if (alreadySelected) {
        continue;
      }

      if (photosSoFar + validFiles.length >= MAX_PHOTOS) {
        errors.push(`${file.name}: an announcement can have at most ${MAX_PHOTOS} photos.`);
        continue;
      }

      validFiles.push(file);
    }

    const newPreviewUrls = validFiles.map((file) => URL.createObjectURL(file));

    this.selectedFiles.update((currentFiles) => [...currentFiles, ...validFiles]);
    this.previewUrls.update((currentUrls) => [...currentUrls, ...newPreviewUrls]);

    this.errorMessage.set(errors.join(' '));
    input.value = '';
  }

  protected removeFile(index: number): void {
    const urlToRemove = this.previewUrls()[index];

    if (urlToRemove) {
      URL.revokeObjectURL(urlToRemove);
    }

    this.selectedFiles.update((files) => files.filter((_, i) => i !== index));
    this.previewUrls.update((urls) => urls.filter((_, i) => i !== index));
  }

  protected onSubmit(): void {
    this.form.markAllAsTouched();

    if (this.form.invalid || this.form.disabled || this.submitting() || !this.hasChanges()) {
      return;
    }

    this.submitting.set(true);
    this.successMessage.set('');
    this.errorMessage.set('');

    // If the announcement already exists, retry only the photo upload.
    if (this.createdAnnouncementId !== undefined) {
      this.uploadSelectedPhotos(this.createdAnnouncementId);
      return;
    }

    const values = this.form.getRawValue();

    const announcement: AnnouncementRequest = {
      type: values.type!,
      species: values.species as Species,
      petName: this.optionalText(values.petName),
      breed: this.optionalText(values.breed),
      color: this.optionalText(values.color),
      distinctiveMarks: this.optionalText(values.distinctiveMarks),
      eventDate: values.eventDate!,
      latitude: values.latitude!,
      longitude: values.longitude!,
      area: values.area!.trim(),
      contactName: values.contactName!.trim(),
      contactPhone: values.contactPhone?.trim() || undefined,
      reward: values.type === 'LOST' && values.reward?.trim() ? Number(values.reward) : null,
    };

    if (this.editId !== undefined) {
      this.saveChanges(this.editId, announcement);
      return;
    }

    this.announcementService.create(announcement).subscribe({
      next: (createdAnnouncement) => {
        this.createdAnnouncementId = createdAnnouncement.id;
        this.uploadSelectedPhotos(createdAnnouncement.id);
      },
      error: (error: unknown) => {
        this.submitting.set(false);
        this.errorMessage.set(
          showFieldErrors(this.form, error, { coordinates: ['latitude', 'longitude'] })
            ? 'Some details are not valid. Please check the highlighted fields.'
            : 'Could not create the announcement. Please check your information and try again.',
        );
      },
    });
  }

  protected serverError(name: string): string | null {
    return this.form.get(name)?.getError('server') ?? null;
  }

  /** Fills the form with the announcement; only its owner may edit it. */
  private loadAnnouncement(id: number): void {
    this.loadingAnnouncement.set(true);
    this.form.disable();

    this.announcementService.getById(id).subscribe({
      next: (announcement) => {
        this.loadingAnnouncement.set(false);

        if (announcement.ownerId !== this.authService.user()?.id) {
          this.errorMessage.set('You can only change your own announcements.');
          return;
        }

        this.existingPhotoCount.set(announcement.photos.length);
        this.form.enable();
        this.form.patchValue({
          type: announcement.type,
          species: announcement.species,
          petName: announcement.petName ?? '',
          breed: announcement.breed ?? '',
          color: announcement.color ?? '',
          distinctiveMarks: announcement.distinctiveMarks ?? '',
          eventDate: announcement.eventDate.slice(0, 16),
          area: announcement.area,
          contactName: announcement.contactName,
          contactPhone: announcement.contactPhone ?? '',
          reward: announcement.reward?.toString() ?? '',
        });

        if (announcement.latitude !== null && announcement.longitude !== null) {
          const location = { latitude: announcement.latitude, longitude: announcement.longitude };
          this.mapCenter.set(location);
          this.selectedLocation.set(location);
          this.form.controls.latitude.setValue(location.latitude);
          this.form.controls.longitude.setValue(location.longitude);
        }

        this.loadedValue.set(JSON.stringify(this.form.getRawValue()));
      },
      error: (error: unknown) => {
        this.loadingAnnouncement.set(false);
        this.errorMessage.set(
          error instanceof HttpErrorResponse && error.status === 404
            ? 'This announcement does not exist.'
            : 'Could not load the announcement. Please try again.',
        );
      },
    });
  }

  private saveChanges(id: number, announcement: AnnouncementRequest): void {
    this.announcementService.update(id, announcement).subscribe({
      next: () => {
        // A photo retry after this only uploads the photos, like on the create page.
        this.createdAnnouncementId = id;
        this.uploadSelectedPhotos(id);
      },
      error: (error: unknown) => {
        this.submitting.set(false);
        if (error instanceof HttpErrorResponse && error.status === 403) {
          this.errorMessage.set('You can only change your own announcements.');
          return;
        }
        this.errorMessage.set(
          showFieldErrors(this.form, error, { coordinates: ['latitude', 'longitude'] })
            ? 'Some details are not valid. Please check the highlighted fields.'
            : 'Could not save the changes. Please check your information and try again.',
        );
      },
    });
  }

  private uploadSelectedPhotos(announcementId: number): void {
    const files = this.selectedFiles();
    const editing = this.editId !== undefined;

    if (files.length === 0) {
      this.submitting.set(false);
      this.successMessage.set(
        editing ? 'Your changes were saved.' : 'Your announcement was created successfully!',
      );
      this.redirectToDetails(announcementId);
      return;
    }

    this.announcementService.uploadPhotos(announcementId, files).subscribe({
      next: () => {
        this.submitting.set(false);
        this.successMessage.set(
          editing
            ? 'Your changes and photos were saved.'
            : 'Your announcement and photos were uploaded successfully!',
        );
        this.redirectToDetails(announcementId);
      },
      error: () => {
        this.submitting.set(false);
        this.errorMessage.set(
          (editing ? 'Your changes were saved' : 'Your announcement was created') +
            ', but the photos could not be uploaded. Check the photos and submit again to retry, or remove them to continue without photos.',
        );
      },
    });
  }

  private redirectToDetails(announcementId: number): void {
    clearTimeout(this.redirectTimeout);
    this.redirectTimeout = setTimeout(() => {
      this.router.navigate(['/announcements', announcementId]);
    }, REDIRECT_DELAY_MS);
  }

  private clearPreviews(): void {
    this.previewUrls().forEach((url) => URL.revokeObjectURL(url));
    this.previewUrls.set([]);
  }

  private optionalText(value: string | null | undefined): string | undefined {
    return value?.trim() || undefined;
  }
}
