import { AnnouncementType, Species } from './announcement.model';

/** One item of GET /notifications. Not called Notification, which is a type of the browser. */
export interface AreaNotification {
  id: number;
  announcement: {
    id: number;
    type: AnnouncementType;
    species: Species;
    petName: string | null;
    area: string;
  };
  createdAt: string;
  read: boolean;
}

/** A new announcement inside this circle creates a notification. */
export interface NotificationArea {
  latitude: number;
  longitude: number;
  radiusKm: number;
}

export const AREA_RADIUS_OPTIONS_KM = [1, 2, 5, 10, 20];
