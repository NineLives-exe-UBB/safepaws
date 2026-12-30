import { Component, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';

import { TagPreview } from '../../components/tag-preview/tag-preview';
import {
  COLOR_EXTRA,
  COLOR_LABELS,
  DEFAULT_TAG_CHOICES,
  tagChoicesFromQueryParams,
  MAX_PET_NAME_LENGTH,
  MAX_QUANTITY,
  priceBreakdown,
  SHAPE_EXTRA,
  SHAPE_LABELS,
  SHIPPING,
  TAG_COLORS,
  TAG_SHAPES,
  TagChoices,
  TagColor,
  TagShape,
  tagChoicesToQueryParams,
} from '../../models/tag.model';

/** The product page: the user designs the tag and sees the price change as they go. */
@Component({
  selector: 'app-tag',
  imports: [TagPreview],
  templateUrl: './tag.html',
  styleUrl: './tag.css',
})
export class TagPage {
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  protected readonly shapes = TAG_SHAPES;
  protected readonly colors = TAG_COLORS;
  protected readonly shapeLabels = SHAPE_LABELS;
  protected readonly colorLabels = COLOR_LABELS;
  protected readonly shapeExtra = SHAPE_EXTRA;
  protected readonly colorExtra = COLOR_EXTRA;
  protected readonly shipping = SHIPPING;
  protected readonly maxNameLength = MAX_PET_NAME_LENGTH;
  protected readonly quantities = Array.from({ length: MAX_QUANTITY }, (_, index) => index + 1);

  /** Coming back from the checkout, the choices are in the URL. */
  private readonly initial: TagChoices =
    tagChoicesFromQueryParams((name) => this.route.snapshot.queryParamMap.get(name)) ??
    DEFAULT_TAG_CHOICES;

  protected readonly petName = signal(this.initial.petName);
  protected readonly shape = signal<TagShape>(this.initial.shape);
  protected readonly color = signal<TagColor>(this.initial.color);
  protected readonly quantity = signal(this.initial.quantity);

  private readonly choices = computed<TagChoices>(() => ({
    petName: this.petName(),
    shape: this.shape(),
    color: this.color(),
    quantity: this.quantity(),
  }));

  protected readonly breakdown = computed(() => priceBreakdown(this.choices()));
  protected readonly canBuy = computed(() => this.petName().trim().length > 0);

  protected setName(value: string): void {
    this.petName.set(value.slice(0, MAX_PET_NAME_LENGTH));
  }

  protected setQuantity(value: string): void {
    this.quantity.set(Number(value));
  }

  protected buy(): void {
    if (!this.canBuy()) {
      return;
    }

    this.router.navigate(['/tag/checkout'], {
      queryParams: tagChoicesToQueryParams(this.choices()),
    });
  }
}
