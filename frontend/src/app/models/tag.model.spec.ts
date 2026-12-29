import {
  COUNTIES,
  tagChoicesFromQueryParams,
  orderTotals,
  priceBreakdown,
  TagChoices,
  tagChoicesToQueryParams,
  unitPrice,
} from './tag.model';

describe('tag model', () => {
  const choices = (extra: Partial<TagChoices> = {}): TagChoices => ({
    petName: 'Mira',
    shape: 'ROUND',
    color: 'SILVER',
    quantity: 1,
    ...extra,
  });

  describe('unitPrice', () => {
    it('should cost 29 lei with the name, round and silver', () => {
      expect(unitPrice('ROUND', 'SILVER')).toBe(29);
    });

    it('should add 5 lei for a bone or a heart', () => {
      expect(unitPrice('BONE', 'SILVER')).toBe(34);
      expect(unitPrice('HEART', 'SILVER')).toBe(34);
    });

    it('should add 4 lei for pink or turquoise and 8 lei for gold', () => {
      expect(unitPrice('ROUND', 'PINK')).toBe(33);
      expect(unitPrice('ROUND', 'TURQUOISE')).toBe(33);
      expect(unitPrice('ROUND', 'GOLD')).toBe(37);
    });

    it('should add the shape and the color together', () => {
      expect(unitPrice('HEART', 'GOLD')).toBe(42);
    });
  });

  describe('orderTotals', () => {
    it('should add the shipping for a card payment', () => {
      expect(orderTotals(choices({ shape: 'HEART', color: 'GOLD', quantity: 2 }), 'CARD')).toEqual({
        unitPrice: 42,
        subtotal: 84,
        shipping: 15,
        codFee: 0,
        total: 99,
      });
    });

    it('should add the cash on delivery fee', () => {
      expect(
        orderTotals(choices({ shape: 'HEART', color: 'GOLD', quantity: 2 }), 'CASH_ON_DELIVERY'),
      ).toEqual({ unitPrice: 42, subtotal: 84, shipping: 15, codFee: 5, total: 104 });
    });
  });

  describe('priceBreakdown', () => {
    it('should show only the base price for one default tag', () => {
      expect(priceBreakdown(choices())).toBe('Base 29 lei');
    });

    it('should multiply the base price for more default tags', () => {
      expect(priceBreakdown(choices({ quantity: 3 }))).toBe('Base 29 lei × 3 = 87 lei');
    });

    it('should show every extra and the total', () => {
      expect(priceBreakdown(choices({ shape: 'HEART', color: 'GOLD', quantity: 2 }))).toBe(
        'Base 29 lei · Heart +5 · Gold +8 = 42 lei × 2 = 84 lei',
      );
    });

    it('should show an extra for one tag without multiplying', () => {
      expect(priceBreakdown(choices({ color: 'PINK' }))).toBe('Base 29 lei · Pink +4 = 33 lei');
    });
  });

  describe('query params', () => {
    const params = (values: Record<string, string>) => (name: string) => values[name] ?? null;

    it('should keep the choices through the URL', () => {
      const chosen = choices({ shape: 'BONE', color: 'TURQUOISE', quantity: 4 });

      expect(tagChoicesFromQueryParams(params(tagChoicesToQueryParams(chosen)))).toEqual(chosen);
    });

    it('should trim the pet name', () => {
      expect(tagChoicesToQueryParams(choices({ petName: '  Mira ' }))['name']).toBe('Mira');
    });

    it.each([
      ['no name', { shape: 'ROUND', color: 'SILVER', quantity: '1' }],
      [
        'a name that is too long',
        { name: 'Mira the Great', shape: 'ROUND', color: 'SILVER', quantity: '1' },
      ],
      ['an unknown shape', { name: 'Mira', shape: 'STAR', color: 'SILVER', quantity: '1' }],
      ['an unknown color', { name: 'Mira', shape: 'ROUND', color: 'RED', quantity: '1' }],
      ['no quantity', { name: 'Mira', shape: 'ROUND', color: 'SILVER' }],
      ['a quantity of 0', { name: 'Mira', shape: 'ROUND', color: 'SILVER', quantity: '0' }],
      ['a quantity of 6', { name: 'Mira', shape: 'ROUND', color: 'SILVER', quantity: '6' }],
      ['a quantity of 1.5', { name: 'Mira', shape: 'ROUND', color: 'SILVER', quantity: '1.5' }],
    ])('should refuse %s', (_case, values) => {
      expect(tagChoicesFromQueryParams(params(values))).toBeNull();
    });
  });

  it('should list the 41 counties and Bucharest', () => {
    expect(COUNTIES).toHaveLength(42);
    expect(COUNTIES).toContain('București');
    expect(COUNTIES).toContain('Cluj');
  });
});
