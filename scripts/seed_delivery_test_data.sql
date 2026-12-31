-- Repeat-safe test fixtures for customer address serviceability and checkout delivery slots.
-- Creates fixtures for every ACTIVE branch, including the starter MAIN branch.
-- Test addresses should use pincode 400001 or 400002.
BEGIN;

INSERT INTO delivery_areas (branch_id, name, pincodes, status)
SELECT b.id, v.name, v.pincodes, 'ACTIVE'
FROM branches b
CROSS JOIN (VALUES
    ('TEST SERVICE AREA - 400001', ARRAY['400001']::TEXT[]),
    ('TEST SERVICE AREA - 400002', ARRAY['400002']::TEXT[])
) AS v(name, pincodes)
WHERE b.status = 'ACTIVE'
  AND NOT EXISTS (
      SELECT 1 FROM delivery_areas a
      WHERE a.branch_id = b.id AND a.name = v.name
  );

INSERT INTO delivery_slots
    (branch_id, name, start_time, end_time, cutoff_time, cutoff_days_before, status)
SELECT b.id, v.name, v.start_time, v.end_time, v.cutoff_time, v.cutoff_days_before, 'ACTIVE'
FROM branches b
CROSS JOIN (VALUES
    ('Test Morning 06:00-09:00', TIME '06:00', TIME '09:00', TIME '21:00', 1),
    ('Test Midday 11:00-14:00', TIME '11:00', TIME '14:00', TIME '21:00', 1),
    ('Test Evening 17:00-20:00', TIME '17:00', TIME '20:00', TIME '21:00', 1)
) AS v(name, start_time, end_time, cutoff_time, cutoff_days_before)
WHERE b.status = 'ACTIVE'
  AND NOT EXISTS (
      SELECT 1 FROM delivery_slots s
      WHERE s.branch_id = b.id AND s.name = v.name
  );

COMMIT;

-- Verification: active branches now have two test service areas and three test slots.
SELECT b.id AS branch_id, b.code AS branch_code, b.name AS branch_name,
       (SELECT COUNT(*) FROM delivery_areas a WHERE a.branch_id = b.id AND a.status = 'ACTIVE') AS active_areas,
       (SELECT COUNT(*) FROM delivery_slots s WHERE s.branch_id = b.id AND s.status = 'ACTIVE') AS active_slots
FROM branches b
WHERE b.status = 'ACTIVE'
ORDER BY b.id;

SELECT b.code AS branch_code, a.name AS area_name, unnest(a.pincodes) AS test_pincode
FROM delivery_areas a
JOIN branches b ON b.id = a.branch_id
WHERE a.name LIKE 'TEST SERVICE AREA%'
ORDER BY b.id, a.id;
