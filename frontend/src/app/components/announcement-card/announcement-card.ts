import { DatePipe } from '@angular/common';
import { Component, computed, inject, input } from '@angular/core';
import { AnnouncementSummary, SPECIES_LABELS } from '../../models/announcement.model';
import { AnnouncementService } from '../../services/announcement.service';
import { RouterLink } from '@angular/router';
import { TYPE_LABELS } from '../../models/announcement-filters.model';
import { DATE_FORMAT } from '../../shared/date-format';
import { AnnouncementBadges } from '../announcement-badges/announcement-badges';

@Component({
  imports: [AnnouncementBadges, DatePipe, RouterLink],
  selector: 'app-announcement-card',
  styleUrl: './announcement-card.css',
  templateUrl: './announcement-card.html',
})
export class AnnouncementCard {
  private readonly announcementService = inject(AnnouncementService);

  readonly announcement = input.required<AnnouncementSummary>();

  protected readonly dateFormat = DATE_FORMAT;

  protected readonly mainPhotoUrl = computed(() =>
    this.announcementService.mainPhotoUrl(this.announcement().photos),
  );

  protected readonly speciesLabel = computed(() => SPECIES_LABELS[this.announcement().species]);
  protected readonly typeLabel = computed(() => TYPE_LABELS[this.announcement().type]);

  protected readonly distanceText = computed(() => {
    const distanceKm = this.announcement().distanceKm;
    return distanceKm == null ? null : `${distanceKm.toFixed(1)} km away`;
  });

  protected readonly posterUrl = computed(() =>
    this.announcementService.posterUrl(this.announcement().id),
  );
}
