/** The answer of GET /api/stats: counts for the whole platform. */
export interface Stats {
  /** Announcements marked as resolved. */
  reunited: number;
  activeLost: number;
  activeFound: number;
  sightings: number;
  users: number;
}
