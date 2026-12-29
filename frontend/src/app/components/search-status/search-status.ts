import { Component, input } from '@angular/core';

import { AnnouncementSearch } from '../../services/announcement-search';

/**
 * What the list and the map show instead of the results: loading, an error, or why nothing was
 * found. Shows nothing once there are announcements.
 */
@Component({
  selector: 'app-search-status',
  templateUrl: './search-status.html',
  styleUrl: './search-status.css',
})
export class SearchStatus {
  readonly search = input.required<AnnouncementSearch>();
}
