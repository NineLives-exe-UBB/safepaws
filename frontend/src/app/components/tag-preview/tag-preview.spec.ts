import { TestBed } from '@angular/core/testing';

import { TagColor, TagShape } from '../../models/tag.model';
import { TagPreview } from './tag-preview';

describe('TagPreview', () => {
  async function render(
    inputs: { name?: string; shape?: TagShape; color?: TagColor } = {},
  ): Promise<SVGElement> {
    const fixture = TestBed.createComponent(TagPreview);
    Object.entries(inputs).forEach(([name, value]) => fixture.componentRef.setInput(name, value));
    await fixture.whenStable();

    return (fixture.nativeElement as HTMLElement).querySelector('svg')!;
  }

  it('should engrave the name, or a placeholder without one', async () => {
    expect((await render({ name: 'Mira' })).querySelector('.name')?.textContent?.trim()).toBe(
      'Mira',
    );
    expect((await render({ name: '  ' })).querySelector('.name')?.textContent?.trim()).toBe(
      'Your pet',
    );
  });

  it('should be silver and round by default', async () => {
    const svg = await render();

    expect(svg.classList).toContain('tag-silver');
    expect(svg.querySelector('circle.body')).not.toBeNull();
  });

  it('should take the chosen color', async () => {
    expect((await render({ color: 'GOLD' })).classList).toContain('tag-gold');
  });

  it('should draw the chosen shape', async () => {
    expect((await render({ shape: 'BONE' })).querySelector('g.body')).not.toBeNull();
    expect((await render({ shape: 'HEART' })).querySelector('path.body')).not.toBeNull();
  });

  it.each(['ROUND', 'BONE', 'HEART'] as const)(
    'should draw the QR code and the brand on the %s tag',
    async (shape) => {
      const svg = await render({ shape });

      expect(svg.querySelectorAll('.qr').length).toBeGreaterThan(0);
      expect(svg.querySelector('.brand')?.textContent?.trim()).toBe('safepaws');
    },
  );

  it('should make long names smaller', async () => {
    expect((await render({ name: 'Mira' })).querySelector('.name')?.getAttribute('font-size')).toBe(
      '28',
    );
    expect(
      (await render({ name: 'Bartholomew1' })).querySelector('.name')?.getAttribute('font-size'),
    ).toBe('17');
  });

  it('should use smaller letters on the bone', async () => {
    expect(
      (await render({ name: 'Mira', shape: 'BONE' }))
        .querySelector('.name')
        ?.getAttribute('font-size'),
    ).toBe('20');
  });

  it('should describe the tag for screen readers', async () => {
    expect(
      (await render({ name: 'Mira', shape: 'HEART', color: 'GOLD' })).getAttribute('aria-label'),
    ).toBe('Heart gold tag engraved with Mira');
  });
});
