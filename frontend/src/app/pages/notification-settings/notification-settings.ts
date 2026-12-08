import { Component, computed, inject, signal } from '@angular/core';

import { MapView } from '../../components/map/map';
import { Coordinates, MapArea, MapPin } from '../../models/map.model';
import { AREA_RADIUS_OPTIONS_KM, NotificationArea } from '../../models/notification.model';
import { LocationService } from '../../services/location.service';
import { NotificationService } from '../../services/notification.service';
import { backendErrorMessage } from '../../shared/messages';

const DEFAULT_RADIUS_KM = 5;

/** A zoom level at which a circle of each radius fits on the map, also on a phone. */
const ZOOM_BY_RADIUS_KM: Record<number, number> = { 1: 13, 2: 12, 5: 11, 10: 10, 20: 9 };

@Component({
  selector: 'app-notification-settings',
  imports: [MapView],
  templateUrl: './notification-settings.html',
  styleUrl: './notification-settings.css',
})
export class NotificationSettings {
  private readonly notificationService = inject(NotificationService);
  private readonly locationService = inject(LocationService);

  protected readonly radiusOptions = AREA_RADIUS_OPTIONS_KM;

  protected readonly loading = signal(true);
  protected readonly savedArea = signal<NotificationArea | null>(null);
  protected readonly center = signal<Coordinates | null>(null);
  protected readonly radiusKm = signal(DEFAULT_RADIUS_KM);
  protected readonly busy = signal(false);
  protected readonly successMessage = signal('');
  protected readonly errorMessage = signal('');

  /** Where the map starts. Choosing a center does not move it. */
  protected readonly view = signal<{ center: Coordinates; zoom: number } | null>(null);

  protected readonly pins = computed<MapPin[]>(() => {
    const center = this.center();

    return center ? [{ ...center, type: 'AREA', label: 'Center of your area' }] : [];
  });

  protected readonly circle = computed<MapArea | null>(() => {
    const center = this.center();

    return center ? { ...center, radiusKm: this.radiusKm() } : null;
  });

  constructor() {
    this.notificationService.getArea().subscribe({
      next: (area) => {
        this.loading.set(false);

        if (area) {
          this.showSaved(area);
        } else {
          this.startNearUser();
        }
      },
      error: (error: unknown) => {
        this.loading.set(false);
        this.errorMessage.set(backendErrorMessage(error, 'Could not load your area.'));
      },
    });
  }

  protected chooseCenter(center: Coordinates): void {
    this.successMessage.set('');
    this.center.set(center);
  }

  protected chooseRadius(value: string): void {
    this.successMessage.set('');
    this.radiusKm.set(Number(value));
  }

  protected save(): void {
    const center = this.center();

    if (!center || this.busy()) {
      return;
    }

    this.startRequest();

    this.notificationService.saveArea({ ...center, radiusKm: this.radiusKm() }).subscribe({
      next: (area) => {
        this.busy.set(false);
        this.savedArea.set(area);
        this.successMessage.set('Your area was saved.');
      },
      error: (error: unknown) => {
        this.busy.set(false);
        this.errorMessage.set(backendErrorMessage(error, 'Could not save your area.'));
      },
    });
  }

  protected remove(): void {
    if (this.busy()) {
      return;
    }

    this.startRequest();

    this.notificationService.deleteArea().subscribe({
      next: () => {
        this.busy.set(false);
        this.savedArea.set(null);
        this.center.set(null);
        this.successMessage.set('Your area was removed.');
      },
      error: (error: unknown) => {
        this.busy.set(false);
        this.errorMessage.set(backendErrorMessage(error, 'Could not remove your area.'));
      },
    });
  }

  private startRequest(): void {
    this.busy.set(true);
    this.successMessage.set('');
    this.errorMessage.set('');
  }

  private showSaved(area: NotificationArea): void {
    const center = { latitude: area.latitude, longitude: area.longitude };
    // the API also accepts other radii, so the next one that can be chosen here is selected
    const radiusKm =
      AREA_RADIUS_OPTIONS_KM.find((option) => option >= area.radiusKm) ??
      AREA_RADIUS_OPTIONS_KM[AREA_RADIUS_OPTIONS_KM.length - 1];

    this.savedArea.set(area);
    this.center.set(center);
    this.radiusKm.set(radiusKm);
    this.view.set({ center, zoom: ZOOM_BY_RADIUS_KM[radiusKm] });
  }

  /** Without a saved area the map starts around the user, when the browser allows it. */
  private async startNearUser(): Promise<void> {
    const location = await this.locationService.getCurrentLocation();

    // the user may have clicked the map while the browser was asking
    if (location && !this.center()) {
      this.view.set({ center: location, zoom: ZOOM_BY_RADIUS_KM[DEFAULT_RADIUS_KM] });
    }
  }
}
