-- The demo announcements of V2 and V3 were written before the accounts, with made-up contacts, and
-- V6 gave them owners without changing the contact. Now every owner is the contact of their own demo
-- announcements, with one made-up phone per account. Only the demo announcements change: they are the
-- ones with the placeholder phones 0700000001 to 0700000022.
UPDATE announcement a
SET contact_name  = u.display_name,
    contact_phone = CASE u.email
                        WHEN 'ana@safepaws.dev' THEN '0700000101'
                        WHEN 'mihai@safepaws.dev' THEN '0700000102'
                        WHEN 'elena@safepaws.dev' THEN '0700000103'
        END
    FROM users u
WHERE a.owner_id = u.id
  AND a.contact_phone BETWEEN '0700000001' AND '0700000022';
