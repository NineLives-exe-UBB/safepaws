export interface Photo {
  id: number;
  url: string;
  isMain: boolean;
}

/** The same limits as the backend: JPG or PNG, at most 5 MB each, at most 5 per announcement. */
export const PHOTO_TYPES = ['image/jpeg', 'image/png'];
export const MAX_PHOTO_SIZE_BYTES = 5 * 1024 * 1024;
export const MAX_PHOTOS = 5;
