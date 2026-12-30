import { Component, inject } from '@angular/core';
import { AnnouncementCard } from '../../components/announcement-card/announcement-card';
import { FilterBar } from '../../components/filter-bar/filter-bar';
import { AnnouncementSearch } from '../../services/announcement-search';
import { SearchStatus } from '../../components/search-status/search-status';

@Component({
  selector: 'app-announcement-list',
  imports: [AnnouncementCard, FilterBar, SearchStatus],
  providers: [AnnouncementSearch],
  templateUrl: './announcement-list.html',
  styleUrl: './announcement-list.css',
})
export class AnnouncementList {
  protected readonly search = inject(AnnouncementSearch);
}
