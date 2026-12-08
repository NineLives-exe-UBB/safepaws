import { AnnouncementType } from './announcement.model';

export interface Coordinates {
  latitude: number;
  longitude: number;
}

/**
 * LOST and FOUND are announcements. SIGHTING is a place where a lost pet was seen. DRAFT is a place
 * the user just clicked, not saved yet: it does not count when the map zooms to show all the pins.
 * AREA is the center of the user's notification area.
 */
export type PinType = AnnouncementType | 'SIGHTING' | 'DRAFT' | 'AREA';

export interface MapPin extends Coordinates {
  type: PinType;
  /** Shown as the tooltip of the pin. */
  label?: string;
  /** Lets the page find what the pin stands for, e.g. to fill its popup. */
  id?: number;
}

/** A circle on the map, for example the notification area. */
export interface MapArea extends Coordinates {
  radiusKm: number;
}

/** What a popup template receives: the pin that was clicked. */
export interface PinPopupContext {
  $implicit: MapPin;
}
