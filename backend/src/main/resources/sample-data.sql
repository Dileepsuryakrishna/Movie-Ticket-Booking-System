BEGIN;

INSERT INTO genre (id, name, created_at, updated_at) VALUES
    ('10000000-0000-0000-0000-000000000001', 'Science Fiction', now(), now()),
    ('10000000-0000-0000-0000-000000000002', 'Drama', now(), now()),
    ('10000000-0000-0000-0000-000000000003', 'Adventure', now(), now()),
    ('10000000-0000-0000-0000-000000000004', 'Comedy', now(), now()),
    ('10000000-0000-0000-0000-000000000005', 'Thriller', now(), now()),
    ('10000000-0000-0000-0000-000000000006', 'Action', now(), now()),
    ('10000000-0000-0000-0000-000000000007', 'Romance', now(), now()),
    ('10000000-0000-0000-0000-000000000008', 'Animation', now(), now()),
    ('10000000-0000-0000-0000-000000000009', 'Mystery', now(), now()),
    ('10000000-0000-0000-0000-000000000010', 'Family', now(), now())
ON CONFLICT (name) DO NOTHING;

INSERT INTO movie (
    id, title, description, duration_minutes, language, release_date,
    certification, poster_url, trailer_url, status, created_at, updated_at
) VALUES
    (
        '20000000-0000-0000-0000-000000000001',
        'The Last Signal',
        'A radio astronomer discovers a repeating signal that changes the course of a remote research mission.',
        128, 'English', '2026-10-02', 'PG-13', NULL, NULL, 'PUBLISHED', now(), now()
    ),
    (
        '20000000-0000-0000-0000-000000000002',
        'Monsoon Letters',
        'Two estranged siblings return to their coastal hometown and uncover a story hidden in their family letters.',
        116, 'Hindi', '2026-11-06', 'PG', NULL, NULL, 'PUBLISHED', now(), now()
    ),
    (
        '20000000-0000-0000-0000-000000000003',
        'Orbit Nine',
        'A trainee crew must work together to bring a damaged orbital station safely back online.',
        142, 'English', '2027-01-15', 'PG-13', NULL, NULL, 'PUBLISHED', now(), now()
    )
ON CONFLICT DO NOTHING;

INSERT INTO movie_genre (movie_id, genre_id)
SELECT movie_id, genre.id
FROM (VALUES
    ('20000000-0000-0000-0000-000000000001'::uuid, 'Science Fiction'),
    ('20000000-0000-0000-0000-000000000001'::uuid, 'Adventure'),
    ('20000000-0000-0000-0000-000000000002'::uuid, 'Drama'),
    ('20000000-0000-0000-0000-000000000003'::uuid, 'Science Fiction'),
    ('20000000-0000-0000-0000-000000000003'::uuid, 'Adventure')
) AS sample_genres(movie_id, genre_name)
JOIN genre ON genre.name = sample_genres.genre_name
ON CONFLICT DO NOTHING;

INSERT INTO theatre (
    id, name, city, address, phone_number, time_zone, active, created_at, updated_at
) VALUES (
    '30000000-0000-0000-0000-000000000001',
    'Reelhouse Central', 'Bengaluru', '12 Cinema Road, Bengaluru',
    NULL, 'Asia/Kolkata', true, now(), now()
)
ON CONFLICT DO NOTHING;

INSERT INTO screen (
    id, theatre_id, name, screen_type, active, created_at, updated_at
) VALUES
    (
        '40000000-0000-0000-0000-000000000001',
        '30000000-0000-0000-0000-000000000001',
        'Screen 1', 'THREE_D', true, now(), now()
    ),
    (
        '40000000-0000-0000-0000-000000000002',
        '30000000-0000-0000-0000-000000000001',
        'Screen 2', 'STANDARD', true, now(), now()
    )
ON CONFLICT DO NOTHING;

INSERT INTO seat (
    id, screen_id, row_label, seat_number, category, active, created_at, updated_at
)
SELECT
    md5('reelhouse-seat-' || screens.id::text || '-' || rows.row_label || '-' || seat_numbers.seat_number::text)::uuid,
    screens.id,
    rows.row_label,
    seat_numbers.seat_number,
    CASE
        WHEN rows.row_label IN ('A', 'B') THEN 'REGULAR'
        WHEN rows.row_label IN ('C', 'D') THEN 'PREMIUM'
        ELSE 'RECLINER'
    END,
    true, now(), now()
FROM (VALUES
    ('40000000-0000-0000-0000-000000000001'::uuid),
    ('40000000-0000-0000-0000-000000000002'::uuid)
) AS screens(id)
CROSS JOIN (VALUES ('A'), ('B'), ('C'), ('D'), ('E')) AS rows(row_label)
CROSS JOIN generate_series(1, 8) AS seat_numbers(seat_number)
ON CONFLICT (screen_id, row_label, seat_number) DO NOTHING;

INSERT INTO movie_show (
    id, movie_id, screen_id, starts_at, ends_at, base_price,
    currency, status, created_at, updated_at, premium_price, recliner_price
) VALUES
    (
        '50000000-0000-0000-0000-000000000001',
        '20000000-0000-0000-0000-000000000001',
        '40000000-0000-0000-0000-000000000001',
        ((current_date + 1)::timestamp + time '18:30') AT TIME ZONE 'Asia/Kolkata',
        ((current_date + 1)::timestamp + time '20:38') AT TIME ZONE 'Asia/Kolkata',
        220.00, 'INR', 'SCHEDULED', now(), now(), 300.00, 450.00
    ),
    (
        '50000000-0000-0000-0000-000000000002',
        '20000000-0000-0000-0000-000000000002',
        '40000000-0000-0000-0000-000000000002',
        ((current_date + 1)::timestamp + time '19:00') AT TIME ZONE 'Asia/Kolkata',
        ((current_date + 1)::timestamp + time '20:56') AT TIME ZONE 'Asia/Kolkata',
        180.00, 'INR', 'SCHEDULED', now(), now(), 250.00, 400.00
    ),
    (
        '50000000-0000-0000-0000-000000000003',
        '20000000-0000-0000-0000-000000000003',
        '40000000-0000-0000-0000-000000000001',
        ((current_date + 2)::timestamp + time '17:00') AT TIME ZONE 'Asia/Kolkata',
        ((current_date + 2)::timestamp + time '19:22') AT TIME ZONE 'Asia/Kolkata',
        240.00, 'INR', 'SCHEDULED', now(), now(), 320.00, 480.00
    )
ON CONFLICT (id) DO UPDATE SET
    starts_at = EXCLUDED.starts_at,
    ends_at = EXCLUDED.ends_at,
    updated_at = now();

INSERT INTO movie (
    id, title, description, duration_minutes, language, release_date,
    certification, poster_url, trailer_url, status, created_at, updated_at
)
SELECT
    md5('reelhouse-movie-' || movie_number::text)::uuid,
    'Reelhouse Feature ' || lpad(movie_number::text, 3, '0'),
    'A sample feature film seeded for browsing and booking-flow testing.',
    90 + movie_number % 60,
    (ARRAY['English', 'Hindi', 'Kannada', 'Tamil', 'Telugu', 'Malayalam'])[
        ((movie_number - 1) % 6) + 1
    ],
    current_date + (movie_number % 91) - 30,
    (ARRAY['U', 'UA', 'PG', 'PG-13'])[((movie_number - 1) % 4) + 1],
    NULL, NULL, 'PUBLISHED', now(), now()
FROM generate_series(1, 100) AS movies(movie_number)
ON CONFLICT DO NOTHING;

INSERT INTO movie_genre (movie_id, genre_id)
SELECT
    md5('reelhouse-movie-' || movie_number::text)::uuid,
    genre.id
FROM generate_series(1, 100) AS movies(movie_number)
CROSS JOIN LATERAL (
    SELECT (ARRAY[
        'Science Fiction', 'Drama', 'Adventure', 'Comedy', 'Thriller',
        'Action', 'Romance', 'Animation', 'Mystery', 'Family'
    ])[((movie_number - 1) % 10) + 1] AS genre_name
) AS selected_genre
JOIN genre ON genre.name = selected_genre.genre_name
ON CONFLICT DO NOTHING;

INSERT INTO theatre (
    id, name, city, address, phone_number, time_zone, active, created_at, updated_at
)
SELECT
    md5('reelhouse-theatre-' || theatre_number::text)::uuid,
    'Reelhouse ' || cities.city || ' ' || lpad(theatre_number::text, 2, '0'),
    cities.city,
    theatre_number || ' Cinema Avenue, ' || cities.city,
    NULL,
    CASE cities.city
        WHEN 'London' THEN 'Europe/London'
        WHEN 'New York' THEN 'America/New_York'
        ELSE 'Asia/Kolkata'
    END,
    true, now(), now()
FROM generate_series(1, 20) AS theatres(theatre_number)
CROSS JOIN LATERAL (
    SELECT (ARRAY[
        'Bengaluru', 'Mumbai', 'Delhi', 'Chennai',
        'Hyderabad', 'Pune', 'London', 'New York'
    ])[((theatre_number - 1) % 8) + 1] AS city
) AS cities
ON CONFLICT DO NOTHING;

INSERT INTO screen (
    id, theatre_id, name, screen_type, active, created_at, updated_at
)
SELECT
    md5('reelhouse-screen-' || theatre_number::text || '-' || screen_number::text)::uuid,
    md5('reelhouse-theatre-' || theatre_number::text)::uuid,
    'Screen ' || screen_number,
    (ARRAY['STANDARD', 'THREE_D', 'IMAX'])[((screen_number - 1) % 3) + 1],
    true, now(), now()
FROM generate_series(1, 20) AS theatres(theatre_number)
CROSS JOIN generate_series(1, 3) AS screens(screen_number)
ON CONFLICT DO NOTHING;

WITH seeded_screens AS (
    SELECT '40000000-0000-0000-0000-000000000001'::uuid AS id
    UNION ALL SELECT '40000000-0000-0000-0000-000000000002'::uuid
    UNION ALL
    SELECT md5('reelhouse-screen-' || theatre_number::text || '-' || screen_number::text)::uuid
    FROM generate_series(1, 20) AS theatres(theatre_number)
    CROSS JOIN generate_series(1, 3) AS screens(screen_number)
)
INSERT INTO seat (
    id, screen_id, row_label, seat_number, category, active, created_at, updated_at
)
SELECT
    md5('reelhouse-seat-' || screens.id::text || '-' || rows.row_label || '-' || seat_number::text)::uuid,
    screens.id,
    rows.row_label,
    seat_number,
    CASE
        WHEN rows.row_number <= 3 THEN 'REGULAR'
        WHEN rows.row_number <= 6 THEN 'PREMIUM'
        ELSE 'RECLINER'
    END,
    true, now(), now()
FROM seeded_screens AS screens
JOIN screen AS existing_screen ON existing_screen.id = screens.id
CROSS JOIN (VALUES
    (1, 'A'), (2, 'B'), (3, 'C'), (4, 'D'),
    (5, 'E'), (6, 'F'), (7, 'G'), (8, 'H')
) AS rows(row_number, row_label)
CROSS JOIN generate_series(1, 10) AS seat_numbers(seat_number)
ON CONFLICT (screen_id, row_label, seat_number) DO NOTHING;

WITH seeded_screens AS (
    SELECT s.id, s.theatre_id,
           row_number() OVER (ORDER BY s.id) AS screen_number
    FROM screen AS s
    WHERE s.id IN (
        '40000000-0000-0000-0000-000000000001'::uuid,
        '40000000-0000-0000-0000-000000000002'::uuid
    )
    OR EXISTS (
        SELECT 1
        FROM generate_series(1, 20) AS theatres(theatre_number)
        CROSS JOIN generate_series(1, 3) AS screens(screen_number)
        WHERE s.id = md5(
            'reelhouse-screen-' || theatre_number::text || '-' || screen_number::text
        )::uuid
    )
),
show_slots AS (
    SELECT day_offset, slot_number, show_time
    FROM generate_series(1, 7) AS days(day_offset)
    CROSS JOIN (VALUES
        (1, time '10:00'),
        (2, time '13:30'),
        (3, time '15:00'),
        (4, time '17:30')
    ) AS slots(slot_number, show_time)
),
scheduled_shows AS (
    SELECT
        screens.id AS screen_id,
        screens.screen_number,
        theatre.time_zone,
        slots.day_offset,
        slots.slot_number,
        slots.show_time,
        ((screens.screen_number + slots.day_offset + slots.slot_number - 2) % 100) + 1 AS movie_number,
        ((current_date + slots.day_offset)::timestamp + slots.show_time)
            AT TIME ZONE theatre.time_zone AS starts_at
    FROM seeded_screens AS screens
    JOIN theatre ON theatre.id = screens.theatre_id
    CROSS JOIN show_slots AS slots
    WHERE NOT (
        slots.slot_number = 4
        AND slots.day_offset = 1
        AND screens.id IN (
            '40000000-0000-0000-0000-000000000001'::uuid,
            '40000000-0000-0000-0000-000000000002'::uuid
        )
    )
    AND NOT (
        slots.day_offset = 2
        AND screens.id = '40000000-0000-0000-0000-000000000001'::uuid
        AND slots.slot_number IN (3, 4)
    )
)
INSERT INTO movie_show (
    id, movie_id, screen_id, starts_at, ends_at, base_price,
    currency, status, created_at, updated_at, premium_price, recliner_price
)
SELECT
    md5(
        'reelhouse-show-' || screen_id::text || '-' ||
        (current_date + day_offset)::text || '-' || slot_number::text
    )::uuid,
    md5('reelhouse-movie-' || movie_number::text)::uuid,
    screen_id,
    starts_at,
    starts_at + ((90 + movie_number % 60) * interval '1 minute'),
    180 + ((movie_number * 7 + slot_number * 13) % 100),
    'INR', 'SCHEDULED', now(), now(),
    260 + ((movie_number * 7 + slot_number * 13) % 100),
    380 + ((movie_number * 7 + slot_number * 13) % 100)
FROM scheduled_shows
ON CONFLICT (id) DO NOTHING;

COMMIT;
