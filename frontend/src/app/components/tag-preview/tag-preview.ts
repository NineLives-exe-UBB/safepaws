import { Component, computed, input } from '@angular/core';

import { COLOR_LABELS, SHAPE_LABELS, TagColor, TagShape } from '../../models/tag.model';

interface QrPlace {
  x: number;
  y: number;
  size: number;
}

/** Where everything goes on each shape, in the 200 × 200 drawing. */
interface Layout {
  ringY: number;
  nameY: number;
  qr: QrPlace | null;
  brandY: number | null;
}

const LAYOUTS: Record<TagShape, Layout> = {
  ROUND: { ringY: 24, nameY: 92, qr: { x: 86, y: 104, size: 28 }, brandY: 154 },
  BONE: { ringY: 62, nameY: 116, qr: null, brandY: null },
  HEART: { ringY: 42, nameY: 84, qr: { x: 88, y: 96, size: 24 }, brandY: 136 },
};

/** A drawn QR code, only for the look: 7 × 7 cells, 1 = dark. */
const QR_PATTERN = ['1110111', '1010101', '1110111', '0001000', '1101011', '0010110', '1110101'];

const QR_CELLS = QR_PATTERN.flatMap((line, row) =>
  [...line].flatMap((cell, col) => (cell === '1' ? [{ row, col }] : [])),
);

/** The tag as it would look: the shape, the color and the engraved pet name. */
@Component({
  selector: 'app-tag-preview',
  templateUrl: './tag-preview.html',
  styleUrl: './tag-preview.css',
})
export class TagPreview {
  readonly name = input('');
  readonly shape = input<TagShape>('ROUND');
  readonly color = input<TagColor>('SILVER');

  protected readonly qrCells = QR_CELLS;
  protected readonly layout = computed(() => LAYOUTS[this.shape()]);
  protected readonly displayName = computed(() => this.name().trim() || 'Your pet');

  /** Longer names get smaller letters, so they still fit on the tag. */
  protected readonly fontSize = computed(() => {
    const length = this.displayName().length;

    return length <= 6 ? 28 : length <= 9 ? 22 : 17;
  });

  protected readonly label = computed(
    () =>
      `${SHAPE_LABELS[this.shape()]} ${COLOR_LABELS[this.color()].toLowerCase()} tag engraved with ${this.displayName()}`,
  );
}
