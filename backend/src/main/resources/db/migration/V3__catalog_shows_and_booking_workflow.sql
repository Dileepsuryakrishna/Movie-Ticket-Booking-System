ALTER TABLE movie ADD COLUMN trailer_url varchar(2048);

ALTER TABLE movie_show
    ADD COLUMN premium_price numeric(10,2),
    ADD COLUMN recliner_price numeric(10,2);
UPDATE movie_show
SET premium_price = base_price,
    recliner_price = base_price;
ALTER TABLE movie_show
    ALTER COLUMN premium_price SET NOT NULL,
    ALTER COLUMN recliner_price SET NOT NULL,
    ADD CONSTRAINT ck_show_category_prices CHECK (
        base_price >= 0 AND premium_price >= 0 AND recliner_price >= 0
    );

ALTER TABLE booking ADD COLUMN lock_group_id uuid;

ALTER TABLE seat DROP CONSTRAINT IF EXISTS seat_category_check;
UPDATE seat SET category = 'REGULAR' WHERE category = 'STANDARD';
ALTER TABLE seat
    ADD CONSTRAINT ck_seat_category CHECK (category IN ('REGULAR', 'PREMIUM', 'RECLINER'));

ALTER TABLE booking_seat DROP CONSTRAINT IF EXISTS booking_seat_allocation_status_check;
ALTER TABLE booking_seat
    ADD CONSTRAINT ck_booking_seat_allocation_status
    CHECK (allocation_status IN ('HELD', 'CONFIRMED', 'RELEASED'));
DROP INDEX IF EXISTS uk_confirmed_show_seat;
CREATE UNIQUE INDEX uk_active_show_seat
    ON booking_seat (show_id, seat_id)
    WHERE allocation_status IN ('HELD', 'CONFIRMED');

CREATE INDEX ix_show_status_start ON movie_show (status, starts_at);
