import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import * as L from 'leaflet';
import { Observable, Subject, of, throwError } from 'rxjs';
import type { Mock } from 'vitest';

import { MapView } from '../../components/map/map';
import { UserLocation } from '../../models/announcement-filters.model';
import { NotificationArea } from '../../models/notification.model';
import { LocationService } from '../../services/location.service';
import { NotificationService } from '../../services/notification.service';
import { NotificationSettings } from './notification-settings';

describe('NotificationSettings', () => {
  const area: NotificationArea = { latitude: 46.7571, longitude: 23.5547, radiusKm: 10 };

  let service: {
    getArea: Mock<() => Observable<NotificationArea | null>>;
    saveArea: Mock<(area: NotificationArea) => Observable<NotificationArea>>;
    deleteArea: Mock<() => Observable<void>>;
  };
  let location: Mock<() => Promise<UserLocation | null>>;
  let fixture: ComponentFixture<NotificationSettings>;
  let element: HTMLElement;

  // jsdom has no layout, so Leaflet would see a map of size 0
  beforeAll(() => {
    Object.defineProperty(HTMLElement.prototype, 'clientWidth', { configurable: true, value: 800 });
    Object.defineProperty(HTMLElement.prototype, 'clientHeight', {
      configurable: true,
      value: 400,
    });
  });

  afterAll(() => {
    Reflect.deleteProperty(HTMLElement.prototype, 'clientWidth');
    Reflect.deleteProperty(HTMLElement.prototype, 'clientHeight');
  });

  const find = <T extends HTMLElement = HTMLElement>(selector: string) =>
    element.querySelector<T>(selector);
  const text = (selector: string) => find(selector)?.textContent?.replace(/\s+/g, ' ').trim();

  const map = () => fixture.debugElement.query(By.directive(MapView)).componentInstance as MapView;
  const leafletMap = () => map()['map'] as L.Map;
  const circles = () => (map()['circleLayer'] as L.LayerGroup).getLayers() as L.Circle[];

  async function render(): Promise<void> {
    TestBed.configureTestingModule({
      providers: [
        { provide: NotificationService, useValue: service },
        { provide: LocationService, useValue: { getCurrentLocation: location } },
      ],
    });
    fixture = TestBed.createComponent(NotificationSettings);
    await fixture.whenStable();
    element = fixture.nativeElement as HTMLElement;
  }

  async function clickMap(latitude: number, longitude: number): Promise<void> {
    leafletMap().fire('click', { latlng: L.latLng(latitude, longitude) });
    await fixture.whenStable();
  }

  async function chooseRadius(value: string): Promise<void> {
    const select = find<HTMLSelectElement>('#radius')!;
    select.value = value;
    select.dispatchEvent(new Event('change'));
    await fixture.whenStable();
  }

  async function press(selector: string): Promise<void> {
    find<HTMLButtonElement>(selector)!.click();
    await fixture.whenStable();
  }

  beforeEach(() => {
    service = {
      getArea: vi.fn(() => of(area)),
      saveArea: vi.fn((value: NotificationArea) => of(value)),
      deleteArea: vi.fn(() => of(undefined)),
    };
    location = vi.fn(() => Promise.resolve(null));
  });

  it('should say that it is loading', async () => {
    service.getArea.mockReturnValue(new Subject<NotificationArea | null>());
    await render();

    expect(text('.status-message')).toBe('Loading your area...');
  });

  it('should offer the radii 1, 2, 5, 10 and 20 km', async () => {
    await render();
    const options = [...element.querySelectorAll('#radius option')].map((option) =>
      option.textContent?.trim(),
    );

    expect(options).toEqual(['1 km', '2 km', '5 km', '10 km', '20 km']);
  });

  describe('with a saved area', () => {
    it('should show it in words and on the map', async () => {
      await render();

      expect(text('.current')).toBe('Your saved area has a radius of 10 km. The map shows it.');
      expect(find<HTMLSelectElement>('#radius')!.value).toBe('10');
      expect(leafletMap().getCenter().lat).toBeCloseTo(area.latitude, 4);
      expect(circles()[0].getRadius()).toBe(10_000);
      expect(element.querySelectorAll('.map-pin-area')).toHaveLength(1);
      expect(location).not.toHaveBeenCalled();
    });

    it('should select the next radius for one that was set through the API', async () => {
      service.getArea.mockReturnValue(of({ ...area, radiusKm: 3 }));
      await render();

      expect(text('.current')).toContain('3 km');
      expect(find<HTMLSelectElement>('#radius')!.value).toBe('5');
    });

    it('should save a new center and radius without moving the map', async () => {
      await render();
      await clickMap(46.8, 23.6);
      await chooseRadius('2');

      expect(circles()[0].getRadius()).toBe(2000);
      expect(leafletMap().getCenter().lat).toBeCloseTo(area.latitude, 4);

      await press('.save');

      expect(service.saveArea).toHaveBeenCalledWith({
        latitude: 46.8,
        longitude: 23.6,
        radiusKm: 2,
      });
      expect(text('.success-message')).toBe('Your area was saved.');
      expect(text('.current')).toContain('2 km');
    });

    it('should remove it', async () => {
      await render();

      await press('.remove');

      expect(service.deleteArea).toHaveBeenCalled();
      expect(text('.success-message')).toBe('Your area was removed.');
      expect(text('.current')).toBe('You have no saved area, so you get no new notifications.');
      expect(circles()).toHaveLength(0);
      expect(find('.remove')).toBeNull();
      expect(find<HTMLButtonElement>('.save')!.disabled).toBe(true);
    });

    it('should say when it cannot be removed', async () => {
      service.deleteArea.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 0 })));
      await render();

      await press('.remove');

      expect(text('.error-message')).toBe('Could not remove your area.');
      expect(circles()).toHaveLength(1);
    });
  });

  describe('without a saved area', () => {
    beforeEach(() => service.getArea.mockReturnValue(of(null)));

    it('should not let the user save before choosing a center', async () => {
      await render();

      expect(find<HTMLButtonElement>('.save')!.disabled).toBe(true);
      expect(find('.remove')).toBeNull();
      expect(circles()).toHaveLength(0);
      expect(text('.field-hint')).toBe('Click on the map to choose the center of your area.');
    });

    it('should start the map around the user', async () => {
      location.mockReturnValue(Promise.resolve({ latitude: 45.75, longitude: 21.23 }));
      await render();
      await fixture.whenStable();

      expect(leafletMap().getCenter().lat).toBeCloseTo(45.75, 4);
    });

    it('should save the clicked center with 5 km by default', async () => {
      await render();
      await clickMap(46.8, 23.6);

      await press('.save');

      expect(service.saveArea).toHaveBeenCalledWith({
        latitude: 46.8,
        longitude: 23.6,
        radiusKm: 5,
      });
      expect(find('.remove')).not.toBeNull();
    });

    it('should save only once while saving', async () => {
      service.saveArea.mockReturnValue(new Subject<NotificationArea>());
      await render();
      await clickMap(46.8, 23.6);

      await press('.save');
      await press('.save');

      expect(service.saveArea).toHaveBeenCalledTimes(1);
    });

    it('should show the field errors of the backend with full stops', async () => {
      service.saveArea.mockReturnValue(
        throwError(
          () =>
            new HttpErrorResponse({
              status: 400,
              error: {
                message: 'Some fields are invalid',
                fieldErrors: [
                  { field: 'latitude', message: 'Latitude is required' },
                  { field: 'radiusKm', message: 'Radius must be between 1 and 20 km' },
                ],
              },
            }),
        ),
      );
      await render();
      await clickMap(46.8, 23.6);

      await press('.save');

      expect(text('.error-message')).toBe(
        'Latitude is required. Radius must be between 1 and 20 km.',
      );
    });
  });

  it('should show why the area could not be loaded', async () => {
    service.getArea.mockReturnValue(
      throwError(
        () => new HttpErrorResponse({ status: 500, error: { message: 'Something went wrong' } }),
      ),
    );
    await render();

    expect(text('.error-message')).toBe('Could not load your area.');
  });
});
