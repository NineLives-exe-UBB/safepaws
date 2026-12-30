import { Injectable, signal } from '@angular/core';

/**
 * The filters last used on the list or on the map, as URL parameters, so that "Back to
 * announcements" on a details page brings the same list back instead of the default one.
 */
@Injectable({ providedIn: 'root' })
export class LastFilters {
  readonly queryParams = signal<Record<string, string>>({});
}
