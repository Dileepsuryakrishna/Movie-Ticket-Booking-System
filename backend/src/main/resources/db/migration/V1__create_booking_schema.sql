CREATE TABLE user_account (
    id uuid PRIMARY KEY,
    full_name varchar(120) NOT NULL,
    email varchar(254) NOT NULL,
    password_hash varchar(255) NOT NULL,
    phone_number varchar(30),
    role varchar(20) NOT NULL CHECK (role IN ('CUSTOMER', 'ADMIN')),
    status varchar(20) NOT NULL CHECK (status IN ('ACTIVE', 'DISABLED')),
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL
);
CREATE UNIQUE INDEX uk_user_email_lower ON user_account (lower(email));

CREATE TABLE genre (
    id uuid PRIMARY KEY,
    name varchar(60) NOT NULL UNIQUE,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL
);

CREATE TABLE movie (
    id uuid PRIMARY KEY,
    title varchar(200) NOT NULL,
    description text,
    duration_minutes integer NOT NULL CHECK (duration_minutes > 0),
    language varchar(60) NOT NULL,
    release_date date,
    certification varchar(20),
    poster_url varchar(2048),
    status varchar(20) NOT NULL CHECK (status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED')),
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL
);
CREATE INDEX ix_movie_title ON movie (lower(title));

CREATE TABLE movie_genre (
    movie_id uuid NOT NULL REFERENCES movie(id) ON DELETE CASCADE,
    genre_id uuid NOT NULL REFERENCES genre(id) ON DELETE RESTRICT,
    PRIMARY KEY (movie_id, genre_id)
);
CREATE INDEX ix_movie_genre_genre ON movie_genre (genre_id, movie_id);

CREATE TABLE theatre (
    id uuid PRIMARY KEY,
    name varchar(160) NOT NULL,
    city varchar(100) NOT NULL,
    address text NOT NULL,
    phone_number varchar(30),
    time_zone varchar(60) NOT NULL DEFAULT 'UTC',
    active boolean NOT NULL DEFAULT true,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL
);
CREATE INDEX ix_theatre_city ON theatre (lower(city));

CREATE TABLE screen (
    id uuid PRIMARY KEY,
    theatre_id uuid NOT NULL REFERENCES theatre(id) ON DELETE RESTRICT,
    name varchar(80) NOT NULL,
    screen_type varchar(20) NOT NULL CHECK (screen_type IN ('STANDARD', 'IMAX', 'THREE_D', 'FOUR_DX', 'OTHER')),
    active boolean NOT NULL DEFAULT true,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    CONSTRAINT uk_screen_theatre_name UNIQUE (theatre_id, name)
);

CREATE TABLE seat (
    id uuid PRIMARY KEY,
    screen_id uuid NOT NULL REFERENCES screen(id) ON DELETE RESTRICT,
    row_label varchar(5) NOT NULL,
    seat_number integer NOT NULL CHECK (seat_number > 0),
    category varchar(20) NOT NULL CHECK (category IN ('STANDARD', 'PREMIUM', 'RECLINER')),
    active boolean NOT NULL DEFAULT true,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    CONSTRAINT uk_seat_screen_label UNIQUE (screen_id, row_label, seat_number),
    CONSTRAINT uk_seat_id_screen UNIQUE (id, screen_id)
);
CREATE INDEX ix_seat_screen ON seat (screen_id);

CREATE TABLE movie_show (
    id uuid PRIMARY KEY,
    movie_id uuid NOT NULL REFERENCES movie(id) ON DELETE RESTRICT,
    screen_id uuid NOT NULL REFERENCES screen(id) ON DELETE RESTRICT,
    starts_at timestamptz NOT NULL,
    ends_at timestamptz NOT NULL,
    base_price numeric(10,2) NOT NULL CHECK (base_price >= 0),
    currency varchar(3) NOT NULL DEFAULT 'INR',
    status varchar(20) NOT NULL CHECK (status IN ('SCHEDULED', 'CANCELLED', 'COMPLETED')),
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    CONSTRAINT ck_show_time CHECK (ends_at > starts_at),
    CONSTRAINT uk_show_id_screen UNIQUE (id, screen_id)
);
CREATE INDEX ix_show_movie_start ON movie_show (movie_id, starts_at);
CREATE INDEX ix_show_screen_start ON movie_show (screen_id, starts_at);

CREATE TABLE booking (
    id uuid PRIMARY KEY,
    user_id uuid NOT NULL REFERENCES user_account(id) ON DELETE RESTRICT,
    show_id uuid NOT NULL REFERENCES movie_show(id) ON DELETE RESTRICT,
    booking_reference varchar(36) NOT NULL UNIQUE,
    total_amount numeric(10,2) NOT NULL CHECK (total_amount >= 0),
    currency varchar(3) NOT NULL DEFAULT 'INR',
    status varchar(24) NOT NULL CHECK (
        status IN ('PENDING_PAYMENT', 'CONFIRMED', 'PAYMENT_FAILED', 'CANCELLED', 'EXPIRED')
    ),
    payment_deadline timestamptz,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    CONSTRAINT uk_booking_id_show UNIQUE (id, show_id)
);
CREATE INDEX ix_booking_user_created ON booking (user_id, created_at DESC);
CREATE INDEX ix_booking_show_status ON booking (show_id, status);

CREATE TABLE booking_seat (
    id uuid PRIMARY KEY,
    booking_id uuid NOT NULL,
    show_id uuid NOT NULL,
    seat_id uuid NOT NULL,
    price_paid numeric(10,2) NOT NULL CHECK (price_paid >= 0),
    allocation_status varchar(16) NOT NULL CHECK (allocation_status IN ('CONFIRMED', 'RELEASED')),
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    CONSTRAINT fk_booking_seat_booking_show
        FOREIGN KEY (booking_id, show_id) REFERENCES booking(id, show_id) ON DELETE RESTRICT,
    CONSTRAINT fk_booking_seat_show
        FOREIGN KEY (show_id) REFERENCES movie_show(id) ON DELETE RESTRICT,
    CONSTRAINT fk_booking_seat_seat
        FOREIGN KEY (seat_id) REFERENCES seat(id) ON DELETE RESTRICT,
    CONSTRAINT uk_booking_seat_once UNIQUE (booking_id, seat_id)
);
CREATE UNIQUE INDEX uk_confirmed_show_seat
    ON booking_seat (show_id, seat_id)
    WHERE allocation_status = 'CONFIRMED';
CREATE INDEX ix_booking_seat_booking ON booking_seat (booking_id);

CREATE TABLE seat_lock (
    id uuid PRIMARY KEY,
    show_id uuid NOT NULL REFERENCES movie_show(id) ON DELETE CASCADE,
    seat_id uuid NOT NULL REFERENCES seat(id) ON DELETE RESTRICT,
    user_id uuid NOT NULL REFERENCES user_account(id) ON DELETE CASCADE,
    lock_group_id uuid NOT NULL,
    expires_at timestamptz NOT NULL,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    CONSTRAINT uk_seat_lock_show_seat UNIQUE (show_id, seat_id)
);
CREATE INDEX ix_seat_lock_expiration ON seat_lock (expires_at);
CREATE INDEX ix_seat_lock_group ON seat_lock (lock_group_id, user_id);

CREATE TABLE payment (
    id uuid PRIMARY KEY,
    booking_id uuid NOT NULL REFERENCES booking(id) ON DELETE RESTRICT,
    amount numeric(10,2) NOT NULL CHECK (amount >= 0),
    currency varchar(3) NOT NULL DEFAULT 'INR',
    provider varchar(40) NOT NULL,
    provider_reference varchar(160) UNIQUE,
    status varchar(24) NOT NULL CHECK (
        status IN ('INITIATED', 'PENDING', 'SUCCEEDED', 'FAILED', 'REFUNDED', 'PARTIALLY_REFUNDED')
    ),
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL
);
CREATE INDEX ix_payment_booking_created ON payment (booking_id, created_at DESC);
CREATE INDEX ix_payment_booking_success ON payment (booking_id) WHERE status = 'SUCCEEDED';

CREATE TABLE ticket (
    id uuid PRIMARY KEY,
    booking_id uuid NOT NULL UNIQUE REFERENCES booking(id) ON DELETE RESTRICT,
    ticket_code uuid NOT NULL UNIQUE,
    status varchar(16) NOT NULL CHECK (status IN ('ISSUED', 'USED', 'VOID')),
    validated_at timestamptz,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL
);

CREATE TABLE review (
    id uuid PRIMARY KEY,
    user_id uuid NOT NULL REFERENCES user_account(id) ON DELETE RESTRICT,
    movie_id uuid NOT NULL REFERENCES movie(id) ON DELETE CASCADE,
    rating smallint NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment text,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    CONSTRAINT uk_review_user_movie UNIQUE (user_id, movie_id)
);
CREATE INDEX ix_review_movie_created ON review (movie_id, created_at DESC);

CREATE FUNCTION assert_confirmed_booking_is_paid() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    IF NEW.status = 'CONFIRMED' AND NOT EXISTS (
        SELECT 1
        FROM payment p
        WHERE p.booking_id = NEW.id
          AND p.status = 'SUCCEEDED'
          AND p.amount = NEW.total_amount
          AND p.currency = NEW.currency
    ) THEN
        RAISE EXCEPTION 'A confirmed booking requires a successful matching payment';
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_confirmed_booking_requires_payment
BEFORE INSERT OR UPDATE OF status, total_amount, currency ON booking
FOR EACH ROW EXECUTE FUNCTION assert_confirmed_booking_is_paid();

CREATE FUNCTION protect_confirmed_booking_payment() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE
    affected_booking_id uuid;
BEGIN
    affected_booking_id := OLD.booking_id;
    IF EXISTS (
        SELECT 1 FROM booking b
        WHERE b.id = affected_booking_id AND b.status = 'CONFIRMED'
    ) AND (
        TG_OP = 'DELETE'
        OR (
            OLD.status = 'SUCCEEDED'
            AND (
                NEW.status <> 'SUCCEEDED'
                OR NEW.amount <> OLD.amount
                OR NEW.currency <> OLD.currency
            )
        )
    ) AND NOT EXISTS (
        SELECT 1 FROM payment p
        JOIN booking b ON b.id = p.booking_id
        WHERE p.booking_id = affected_booking_id
          AND p.status = 'SUCCEEDED'
          AND p.amount = b.total_amount
          AND p.currency = b.currency
          AND p.id <> OLD.id
    ) THEN
        RAISE EXCEPTION 'Cannot remove the valid payment from a confirmed booking';
    END IF;
    IF TG_OP = 'DELETE' THEN
        RETURN OLD;
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_confirmed_booking_keeps_payment
BEFORE UPDATE OR DELETE ON payment
FOR EACH ROW EXECUTE FUNCTION protect_confirmed_booking_payment();

CREATE FUNCTION assert_seat_matches_show_screen() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE
    show_screen_id uuid;
    seat_screen_id uuid;
BEGIN
    SELECT screen_id INTO show_screen_id
    FROM movie_show WHERE id = NEW.show_id;
    SELECT screen_id INTO seat_screen_id
    FROM seat WHERE id = NEW.seat_id;
    IF show_screen_id IS DISTINCT FROM seat_screen_id THEN
        RAISE EXCEPTION 'Seat must belong to the screen hosting the show';
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_booking_seat_matches_show
BEFORE INSERT OR UPDATE OF show_id, seat_id ON booking_seat
FOR EACH ROW EXECUTE FUNCTION assert_seat_matches_show_screen();

CREATE TRIGGER trg_seat_lock_matches_show
BEFORE INSERT OR UPDATE OF show_id, seat_id ON seat_lock
FOR EACH ROW EXECUTE FUNCTION assert_seat_matches_show_screen();

CREATE FUNCTION assert_ticket_booking_confirmed() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM booking
        WHERE id = NEW.booking_id AND status = 'CONFIRMED'
    ) THEN
        RAISE EXCEPTION 'A ticket can only be issued for a confirmed booking';
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_ticket_requires_confirmed_booking
BEFORE INSERT OR UPDATE OF booking_id ON ticket
FOR EACH ROW EXECUTE FUNCTION assert_ticket_booking_confirmed();
