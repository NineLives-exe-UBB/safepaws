import { Announcement, AnnouncementSummary } from '../models/announcement.model';

/**
 * A lost cat as the list of announcements returns it. Every test changes only what it checks, so
 * the rest of the fields stay the same in all the tests.
 */
export function testSummary(overrides: Partial<AnnouncementSummary> = {}): AnnouncementSummary {
  return {
    id: 15,
    type: 'LOST',
    petName: 'Misi',
    species: 'CAT',
    area: 'Mănăștur, Cluj-Napoca',
    latitude: 46.7712,
    longitude: 23.6236,
    eventDate: '2026-10-30T18:00:00',
    status: 'ACTIVE',
    photos: [],
    ...overrides,
  };
}

/** The same lost cat as GET /announcements/{id} returns it, owned by the user with the id 5. */
export function testAnnouncement(overrides: Partial<Announcement> = {}): Announcement {
  return {
    ...testSummary({ id: 9 }),
    ownerId: 5,
    breed: null,
    color: null,
    distinctiveMarks: null,
    contactName: 'Ana Pop',
    contactPhone: null,
    createdAt: '2026-11-01T14:30:00',
    ...overrides,
  };
}
