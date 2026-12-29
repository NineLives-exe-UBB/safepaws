import { Component, DestroyRef, inject, input, signal } from '@angular/core';

import { AnnouncementSummary, SPECIES_LABELS } from '../../models/announcement.model';
import { TYPE_LABELS } from '../../models/announcement.model';

type ShareFields = Pick<AnnouncementSummary, 'id' | 'type' | 'species' | 'petName' | 'area'>;

/** How long "Link copied." stays on the screen. */
const COPIED_MESSAGE_MS = 3000;

/** E.g. "Lost cat: Mira, near Mănăștur. Help bring them home:" — the link comes after it. */
export function shareText({ type, species, petName, area }: ShareFields): string {
  const what = `${TYPE_LABELS[type]} ${SPECIES_LABELS[species].toLowerCase()}`;
  const name = petName?.trim();

  return type === 'LOST'
    ? `${what}${name ? `: ${name},` : ''} near ${area}. Help bring them home:`
    : `${what}${name ? `: ${name},` : ''} near ${area}. Is it yours?`;
}

/** The address of the details page, the one that is shared. */
export function shareUrl(id: number): string {
  return `${window.location.origin}/announcements/${id}`;
}

/**
 * The phone's own share sheet where the browser has one; otherwise a menu with WhatsApp,
 * Facebook and "Copy link".
 */
@Component({
  selector: 'app-share-button',
  styleUrl: './share-button.css',
  templateUrl: './share-button.html',
})
export class ShareButton {
  readonly announcement = input.required<ShareFields>();

  protected readonly menuOpen = signal(false);
  protected readonly copyMessage = signal('');

  private copiedTimer: ReturnType<typeof setTimeout> | undefined;

  constructor() {
    inject(DestroyRef).onDestroy(() => clearTimeout(this.copiedTimer));
  }

  protected get text(): string {
    return shareText(this.announcement());
  }

  protected get url(): string {
    return shareUrl(this.announcement().id);
  }

  protected get whatsappUrl(): string {
    return `https://wa.me/?text=${encodeURIComponent(`${this.text} ${this.url}`)}`;
  }

  protected get facebookUrl(): string {
    return `https://www.facebook.com/sharer/sharer.php?u=${encodeURIComponent(this.url)}`;
  }

  protected async share(): Promise<void> {
    if (typeof navigator.share !== 'function') {
      this.menuOpen.update((open) => !open);
      return;
    }

    try {
      await navigator.share({ title: 'SafePaws', text: this.text, url: this.url });
    } catch {
      // closed by the user, or the browser refused: nothing to tell
    }
  }

  protected async copyLink(): Promise<void> {
    this.closeMenu();

    try {
      await navigator.clipboard.writeText(this.url);
      this.showCopyMessage('Link copied.');
    } catch {
      this.showCopyMessage('Could not copy the link.');
    }
  }

  protected closeMenu(): void {
    this.menuOpen.set(false);
  }

  private showCopyMessage(message: string): void {
    clearTimeout(this.copiedTimer);
    this.copyMessage.set(message);
    this.copiedTimer = setTimeout(() => this.copyMessage.set(''), COPIED_MESSAGE_MS);
  }
}
