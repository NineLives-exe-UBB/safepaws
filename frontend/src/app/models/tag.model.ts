export type TagShape = 'ROUND' | 'BONE' | 'HEART';
export type TagColor = 'SILVER' | 'PINK' | 'TURQUOISE' | 'GOLD';
export type PaymentMethod = 'CARD' | 'CASH_ON_DELIVERY';

/** In the order they are offered; the first one is the default. */
export const TAG_SHAPES: TagShape[] = ['ROUND', 'BONE', 'HEART'];
export const TAG_COLORS: TagColor[] = ['SILVER', 'PINK', 'TURQUOISE', 'GOLD'];

export const SHAPE_LABELS: Record<TagShape, string> = {
  ROUND: 'Round',
  BONE: 'Bone',
  HEART: 'Heart',
};

export const COLOR_LABELS: Record<TagColor, string> = {
  SILVER: 'Silver',
  PINK: 'Pink',
  TURQUOISE: 'Turquoise',
  GOLD: 'Gold',
};

/** Prices in lei, the same as on the backend, which is the one that charges. */
export const TAG_BASE_PRICE = 29;
export const SHAPE_EXTRA: Record<TagShape, number> = { ROUND: 0, BONE: 5, HEART: 5 };
export const COLOR_EXTRA: Record<TagColor, number> = { SILVER: 0, PINK: 4, TURQUOISE: 4, GOLD: 8 };
export const SHIPPING = 15;
export const COD_FEE = 5;

export const MAX_PET_NAME_LENGTH = 12;
export const MAX_QUANTITY = 5;

/** What the user chooses on the /tag page. */
export interface TagChoices {
  petName: string;
  shape: TagShape;
  color: TagColor;
  quantity: number;
}

export const DEFAULT_TAG_CHOICES: TagChoices = {
  petName: '',
  shape: 'ROUND',
  color: 'SILVER',
  quantity: 1,
};

export interface OrderTotals {
  unitPrice: number;
  subtotal: number;
  shipping: number;
  codFee: number;
  total: number;
}

/** The base price, with the name, the round shape and the silver color, plus the extras. */
export function unitPrice(shape: TagShape, color: TagColor): number {
  return TAG_BASE_PRICE + SHAPE_EXTRA[shape] + COLOR_EXTRA[color];
}

export function orderTotals(choices: TagChoices, paymentMethod: PaymentMethod): OrderTotals {
  const price = unitPrice(choices.shape, choices.color);
  const subtotal = price * choices.quantity;
  const codFee = paymentMethod === 'CASH_ON_DELIVERY' ? COD_FEE : 0;

  return {
    unitPrice: price,
    subtotal,
    shipping: SHIPPING,
    codFee,
    total: subtotal + SHIPPING + codFee,
  };
}

/** E.g. "Base 29 lei · Heart +5 · Gold +8 = 42 lei × 2 = 84 lei"; only the parts that apply. */
export function priceBreakdown({ shape, color, quantity }: TagChoices): string {
  const extras = [
    SHAPE_EXTRA[shape] > 0 ? `${SHAPE_LABELS[shape]} +${SHAPE_EXTRA[shape]}` : '',
    COLOR_EXTRA[color] > 0 ? `${COLOR_LABELS[color]} +${COLOR_EXTRA[color]}` : '',
  ].filter(Boolean);
  const price = unitPrice(shape, color);

  let text = [`Base ${TAG_BASE_PRICE} lei`, ...extras].join(' · ');

  if (extras.length > 0) {
    text += ` = ${price} lei`;
  }
  if (quantity > 1) {
    text += ` × ${quantity} = ${price * quantity} lei`;
  }

  return text;
}

/** The choices in the URL of the checkout, so they are kept through the login. */
export function toQueryParams(choices: TagChoices): Record<string, string> {
  return {
    name: choices.petName.trim(),
    shape: choices.shape,
    color: choices.color,
    quantity: String(choices.quantity),
  };
}

/** The choices from the URL of the checkout, or null when one of them is missing or wrong. */
export function fromQueryParams(get: (name: string) => string | null): TagChoices | null {
  const petName = get('name')?.trim() ?? '';
  const shape = get('shape') as TagShape;
  const color = get('color') as TagColor;
  const quantity = Number(get('quantity'));

  const valid =
    petName.length > 0 &&
    petName.length <= MAX_PET_NAME_LENGTH &&
    TAG_SHAPES.includes(shape) &&
    TAG_COLORS.includes(color) &&
    Number.isInteger(quantity) &&
    quantity >= 1 &&
    quantity <= MAX_QUANTITY;

  return valid ? { petName, shape, color, quantity } : null;
}

/** The 41 counties and Bucharest, spelled as on the backend (RomanianCounties.java). */
export const COUNTIES: string[] = [
  'Alba',
  'Arad',
  'Argeș',
  'Bacău',
  'Bihor',
  'Bistrița-Năsăud',
  'Botoșani',
  'Brașov',
  'Brăila',
  'București',
  'Buzău',
  'Caraș-Severin',
  'Călărași',
  'Cluj',
  'Constanța',
  'Covasna',
  'Dâmbovița',
  'Dolj',
  'Galați',
  'Giurgiu',
  'Gorj',
  'Harghita',
  'Hunedoara',
  'Ialomița',
  'Iași',
  'Ilfov',
  'Maramureș',
  'Mehedinți',
  'Mureș',
  'Neamț',
  'Olt',
  'Prahova',
  'Sălaj',
  'Satu Mare',
  'Sibiu',
  'Suceava',
  'Teleorman',
  'Timiș',
  'Tulcea',
  'Vâlcea',
  'Vaslui',
  'Vrancea',
];

/** The same card fields as for the boost. Demo cards only, no real payment. */
export interface CardDetails {
  /** Digits only. */
  cardNumber: string;
  holderName: string;
  expMonth: number;
  /** With the century, e.g. 2030. */
  expYear: number;
  cvc: string;
}

/** The body of POST /api/tag-orders. The prices are not sent: the backend calculates them. */
export interface TagOrderRequest {
  petName: string;
  shape: TagShape;
  color: TagColor;
  quantity: number;
  fullName: string;
  /** Only for the confirmation; null when the user did not type one. */
  email: string | null;
  phone: string;
  address: string;
  city: string;
  county: string;
  postalCode: string;
  paymentMethod: PaymentMethod;
  /** Only for CARD; null for cash on delivery. */
  card: CardDetails | null;
}

export interface TagOrderResponse {
  orderNumber: string;
  petName: string;
  shape: TagShape;
  color: TagColor;
  quantity: number;
  unitPrice: number;
  subtotal: number;
  shipping: number;
  codFee: number;
  total: number;
  paymentMethod: PaymentMethod;
  estimatedDelivery: string;
}
