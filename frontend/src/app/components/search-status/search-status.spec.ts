import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';

import { AnnouncementSummary } from '../../models/announcement.model';
import { AnnouncementSearch } from '../../services/announcement-search';
import { SearchStatus } from './search-status';

describe('SearchStatus', () => {
  let fixture: ComponentFixture<SearchStatus>;

  const search = {
    loading: signal(false),
    failed: signal(false),
    announcements: signal<AnnouncementSummary[]>([]),
    filtersActive: signal(false),
  };

  const text = () => (fixture.nativeElement as HTMLElement).textContent?.trim() ?? '';

  beforeEach(async () => {
    search.loading.set(false);
    search.failed.set(false);
    search.announcements.set([]);
    search.filtersActive.set(false);

    await TestBed.configureTestingModule({ imports: [SearchStatus] }).compileComponents();
    fixture = TestBed.createComponent(SearchStatus);
    fixture.componentRef.setInput('search', search as unknown as AnnouncementSearch);
  });

  it('should say it is loading', () => {
    search.loading.set(true);
    fixture.detectChanges();

    expect(text()).toBe('Loading announcements...');
  });

  it('should show the error when the search failed', () => {
    search.failed.set(true);
    fixture.detectChanges();

    expect(text()).toContain('Could not load the announcements');
  });

  it('should tell an empty platform from filters that match nothing', () => {
    fixture.detectChanges();
    expect(text()).toBe('There are no announcements yet.');

    search.filtersActive.set(true);
    fixture.detectChanges();
    expect(text()).toBe('No announcements match your filters.');
  });

  it('should show nothing when there are announcements', () => {
    search.announcements.set([{ id: 1 } as AnnouncementSummary]);
    fixture.detectChanges();

    expect(text()).toBe('');
  });
});
