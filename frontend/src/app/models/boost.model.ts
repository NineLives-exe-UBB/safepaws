import { AnnouncementStatus } from './announcement.model';
export const BOOST_DAYS = 7;
export const BOOST_PRICE_LEI = 9.99;

/** The body of POST /api/announcements/{id}/boost. Demo cards only, no real payment. */
export interface BoostRequest {
  /** Digits only. */
  cardNumber: string;
  holderName: string;
  expMonth: number;
  /** With the century, e.g. 2030. */
  expYear: number;
  cvc: string;
  /** Only for the confirmation; null when the user did not type one. */
  email: string | null;
}

export interface BoostResponse {
  /** Until when the announcement is at the top of the list, without a time zone. */
  boostedUntil: string;
}

/**
 * A boost counts only on an active announcement, and only while its end is still in the future.
 * A resolved announcement keeps the date, so the boost goes on if it becomes active again in time.
 */
export function isBoosted(
  boostedUntil: string | null | undefined,
  status: AnnouncementStatus,
): boolean {
  return status === 'ACTIVE' && !!boostedUntil && new Date(boostedUntil).getTime() > Date.now();
}
