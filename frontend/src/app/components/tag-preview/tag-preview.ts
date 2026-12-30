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
  qr: QrPlace;
  /** Where the name and "safepaws" start, or their middle when they are centered. */
  textX: number;
  anchor: 'middle' | 'start';
  nameY: number;
  brandY: number;
  /** Smaller letters, for the narrow middle of the bone. */
  compact: boolean;
}

const LAYOUTS: Record<TagShape, Layout> = {
  ROUND: {
    ringY: 24,
    qr: { x: 86, y: 104, size: 28 },
    textX: 100,
    anchor: 'middle',
    nameY: 92,
    brandY: 154,
    compact: false,
  },
  // the middle of the bone is low but wide, so the QR code goes left and the text next to it
  BONE: {
    ringY: 62,
    qr: { x: 48, y: 95, size: 26 },
    textX: 82,
    anchor: 'start',
    nameY: 111,
    brandY: 124,
    compact: true,
  },
  HEART: {
    ringY: 42,
    qr: { x: 88, y: 96, size: 24 },
    textX: 100,
    anchor: 'middle',
    nameY: 84,
    brandY: 136,
    compact: false,
  },
};

/** The letters of the name for 1-6, 7-9 and 10-12 letters. */
const FONT_SIZES = { normal: [28, 22, 17], compact: [20, 15, 11] };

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
    const [short, medium, long] = FONT_SIZES[this.layout().compact ? 'compact' : 'normal'];

    return length <= 6 ? short : length <= 9 ? medium : long;
  });

  protected readonly label = computed(
    () =>
      `${SHAPE_LABELS[this.shape()]} ${COLOR_LABELS[this.color()].toLowerCase()} tag engraved with ${this.displayName()}`,
  );
}
