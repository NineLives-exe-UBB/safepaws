/** How a SafePaws Tag order is paid. The boost is always paid by card. */
export type PaymentMethod = 'CARD' | 'CASH_ON_DELIVERY';

/** The card fields of the demo payments, the boost and the tag orders. Demo cards only, no real payment. */
export interface CardDetails {
  /** Digits only. */
  cardNumber: string;
  holderName: string;
  expMonth: number;
  /** With the century, e.g. 2030. */
  expYear: number;
  cvc: string;
}
