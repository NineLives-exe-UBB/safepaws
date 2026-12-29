import { Photo } from './photo.model';

export type AnnouncementType = 'LOST' | 'FOUND';
export type AnnouncementStatus = 'ACTIVE' | 'RESOLVED';
export type Species = 'CAT' | 'DOG' | 'OTHER';

export const SPECIES_LABELS: Record<Species, string> = {
  CAT: 'Cat',
  DOG: 'Dog',
  OTHER: 'Other',
};

export const TYPE_LABELS: Record<AnnouncementType, string> = {
  LOST: 'Lost',
  FOUND: 'Found',
};

export const STATUS_LABELS: Record<AnnouncementStatus, string> = {
  ACTIVE: 'Active',
  RESOLVED: 'Resolved',
};

export interface AnnouncementRequest {
  type: AnnouncementType;
  species: Species;
  petName?: string;
  breed?: string;
  color?: string;
  distinctiveMarks?: string;
  eventDate: string;
  latitude?: number;
  longitude?: number;
  area: string;
  contactName: string;
  contactPhone?: string | null;
  /** In lei, only for a lost pet; null when there is none. */
  reward?: number | null;
}

export interface AnnouncementSummary {
  id: number;
  type: AnnouncementType;
  petName: string | null;
  species: Species;
  area: string;
  latitude: number | null;
  longitude: number | null;
  eventDate: string;
  status: AnnouncementStatus;
  photos: Photo[];
  distanceKm?: number | null;
  reward?: number | null;
  /** While this is in the future, the announcement is at the top of the list. */
  boostedUntil?: string | null;
}

export interface Announcement extends AnnouncementSummary {
  ownerId: number | null;
  breed: string | null;
  color: string | null;
  distinctiveMarks: string | null;
  contactName: string;
  contactPhone: string | null;
  createdAt: string;
}
