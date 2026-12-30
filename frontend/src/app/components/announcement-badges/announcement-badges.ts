import { Component, computed, input } from '@angular/core';

import { AnnouncementStatus } from '../../models/announcement.model';
import { isBoosted } from '../../models/boost.model';

/** "Reward: 200 lei" and "Boosted", each only when it applies. Nothing when neither does. */
@Component({
  selector: 'app-announcement-badges',
  templateUrl: './announcement-badges.html',
  styleUrl: './announcement-badges.css',
})
export class AnnouncementBadges {
  readonly status = input.required<AnnouncementStatus>();
  readonly reward = input<number | null | undefined>(null);
  readonly boostedUntil = input<string | null | undefined>(null);

  protected readonly boosted = computed(() => isBoosted(this.boostedUntil(), this.status()));
}
