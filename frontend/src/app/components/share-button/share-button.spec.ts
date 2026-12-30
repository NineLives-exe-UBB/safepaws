import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ShareButton, shareText, shareUrl } from './share-button';

describe('ShareButton', () => {
  const lostCat = {
    id: 23,
    type: 'LOST' as const,
    species: 'CAT' as const,
    petName: 'Mira',
    area: 'Mănăștur',
  };

  let fixture: ComponentFixture<ShareButton>;
  let element: HTMLElement;

  async function render(announcement = lostCat): Promise<void> {
    fixture = TestBed.createComponent(ShareButton);
    fixture.componentRef.setInput('announcement', announcement);
    await fixture.whenStable();
    element = fixture.nativeElement as HTMLElement;
  }

  async function clickShare(): Promise<void> {
    element.querySelector<HTMLButtonElement>('.share-button')?.click();
    await fixture.whenStable();
  }

  const menuItems = () =>
    [...element.querySelectorAll('.menu [role="menuitem"]')].map((item) =>
      item.textContent?.trim(),
    );

  function setNavigator(name: 'share' | 'clipboard', value: unknown): void {
    Object.defineProperty(navigator, name, { configurable: true, value });
  }

  afterEach(() => {
    Reflect.deleteProperty(navigator, 'share');
    Reflect.deleteProperty(navigator, 'clipboard');
    vi.useRealTimers();
  });

  describe('shareText', () => {
    it('should call another lost animal a pet and another found one an animal', () => {
      expect(shareText({ ...lostCat, species: 'OTHER', petName: 'Bunny' })).toBe(
        'Lost pet: Bunny, near Mănăștur. Help bring them home:',
      );
      expect(shareText({ ...lostCat, type: 'FOUND', species: 'OTHER', petName: null })).toBe(
        'Found animal near Mănăștur. Is it yours?',
      );
    });

    it('should ask for help for a lost pet', () => {
      expect(shareText(lostCat)).toBe('Lost cat: Mira, near Mănăștur. Help bring them home:');
    });

    it('should ask the owner for a found pet', () => {
      expect(shareText({ ...lostCat, type: 'FOUND', species: 'DOG', petName: 'Rex' })).toBe(
        'Found dog: Rex, near Mănăștur. Is it yours?',
      );
    });

    it('should leave out the name when the pet has none', () => {
      expect(shareText({ ...lostCat, type: 'FOUND', species: 'DOG', petName: null })).toBe(
        'Found dog near Mănăștur. Is it yours?',
      );
      expect(shareText({ ...lostCat, petName: '  ' })).toBe(
        'Lost cat near Mănăștur. Help bring them home:',
      );
    });
  });

  it('should share the address of the details page', () => {
    expect(shareUrl(23)).toBe(`${window.location.origin}/announcements/23`);
  });

  describe('with the share sheet of the browser', () => {
    it('should open it with the text and the link', async () => {
      const share = vi.fn(() => Promise.resolve());
      setNavigator('share', share);
      await render();

      await clickShare();

      expect(share).toHaveBeenCalledWith({
        title: 'SafePaws',
        text: 'Lost cat: Mira, near Mănăștur. Help bring them home:',
        url: shareUrl(23),
      });
      expect(element.querySelector('.menu')).toBeNull();
    });

    it('should say nothing when the user closes it', async () => {
      setNavigator(
        'share',
        vi.fn(() => Promise.reject(new DOMException('', 'AbortError'))),
      );
      await render();

      await clickShare();

      expect(element.querySelector('.copy-message')).toBeNull();
    });
  });

  describe('without the share sheet', () => {
    it('should open and close a menu with WhatsApp, Facebook and Copy link', async () => {
      await render();

      await clickShare();
      expect(menuItems()).toEqual(['WhatsApp', 'Facebook', 'Copy link']);

      await clickShare();
      expect(element.querySelector('.menu')).toBeNull();
    });

    it('should send the text and the link to WhatsApp', async () => {
      await render();
      await clickShare();

      const href = element.querySelector('.menu a')?.getAttribute('href') ?? '';

      expect(href.startsWith('https://wa.me/?text=')).toBe(true);
      expect(decodeURIComponent(href.split('text=')[1])).toBe(
        `Lost cat: Mira, near Mănăștur. Help bring them home: ${shareUrl(23)}`,
      );
    });

    it('should send the link to Facebook', async () => {
      await render();
      await clickShare();

      expect(element.querySelectorAll('.menu a')[1].getAttribute('href')).toBe(
        `https://www.facebook.com/sharer/sharer.php?u=${encodeURIComponent(shareUrl(23))}`,
      );
    });

    it('should copy the link and say so for a few seconds', async () => {
      const writeText = vi.fn(() => Promise.resolve());
      setNavigator('clipboard', { writeText });
      await render();
      await clickShare();
      vi.useFakeTimers();

      element.querySelector<HTMLButtonElement>('.menu button')?.click();
      await vi.advanceTimersByTimeAsync(0);
      fixture.detectChanges();

      expect(writeText).toHaveBeenCalledWith(shareUrl(23));
      expect(element.querySelector('.menu')).toBeNull();
      expect(element.querySelector('.copy-message')?.textContent?.trim()).toBe('Link copied.');

      await vi.advanceTimersByTimeAsync(3000);
      fixture.detectChanges();
      expect(element.querySelector('.copy-message')).toBeNull();
    });

    it('should say when the link could not be copied', async () => {
      setNavigator('clipboard', { writeText: vi.fn(() => Promise.reject(new Error('denied'))) });
      await render();
      await clickShare();

      element.querySelector<HTMLButtonElement>('.menu button')?.click();
      await vi.waitFor(() =>
        expect(element.querySelector('.copy-message')?.textContent?.trim()).toBe(
          'Could not copy the link.',
        ),
      );
    });
  });
});
