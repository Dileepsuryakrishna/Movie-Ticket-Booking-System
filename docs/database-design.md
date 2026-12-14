# Database Design (Step 2)

PostgreSQL is the source of truth. The initial schema is versioned by Flyway in
`backend/src/main/resources/db/migration/V1__create_booking_schema.sql`;
Hibernate validates the mapped entities and does not mutate the schema.

## ER diagram

```mermaid
erDiagram
    USER_ACCOUNT ||--o{ BOOKING : places
    USER_ACCOUNT ||--o{ SEAT_LOCK : owns
    USER_ACCOUNT ||--o{ REVIEW : writes
    MOVIE ||--o{ MOVIE_SHOW : screens
    MOVIE ||--o{ MOVIE_GENRE : has
    GENRE ||--o{ MOVIE_GENRE : classifies
    THEATRE ||--o{ SCREEN : contains
    SCREEN ||--o{ SEAT : contains
    SCREEN ||--o{ MOVIE_SHOW : hosts
    MOVIE_SHOW ||--o{ BOOKING : receives
    MOVIE_SHOW ||--o{ BOOKING_SEAT : allocates
    SEAT ||--o{ BOOKING_SEAT : reserved_as
    BOOKING ||--|{ BOOKING_SEAT : contains
    MOVIE_SHOW ||--o{ SEAT_LOCK : temporarily_locks
    SEAT ||--o{ SEAT_LOCK : temporarily_locked
    BOOKING ||--o{ PAYMENT : has_attempts
    BOOKING ||--o| TICKET : issues
    MOVIE ||--o{ REVIEW : receives

    USER_ACCOUNT {
        uuid id PK
        varchar full_name
        varchar email UK
        varchar password_hash
        varchar phone_number
        varchar profile_image_url
        varchar role
        varchar status
        timestamptz created_at
        timestamptz updated_at
    }
    MOVIE {
        uuid id PK
        varchar title
        text description
        integer duration_minutes
        varchar language
        date release_date
        varchar certification
        varchar poster_url
        varchar status
        timestamptz created_at
        timestamptz updated_at
    }
    GENRE {
        uuid id PK
        varchar name UK
        timestamptz created_at
        timestamptz updated_at
    }
    THEATRE {
        uuid id PK
        varchar name
        varchar city
        text address
        varchar phone_number
        varchar time_zone
        boolean active
        timestamptz created_at
        timestamptz updated_at
    }
    SCREEN {
        uuid id PK
        uuid theatre_id FK
        varchar name
        varchar screen_type
        boolean active
        timestamptz created_at
        timestamptz updated_at
    }
    SEAT {
        uuid id PK
        uuid screen_id FK
        varchar row_label
        integer seat_number
        varchar category
        boolean active
        timestamptz created_at
        timestamptz updated_at
    }
    MOVIE_SHOW {
        uuid id PK
        uuid movie_id FK
        uuid screen_id FK
        timestamptz starts_at
        timestamptz ends_at
        numeric base_price
        varchar currency
        varchar status
        timestamptz created_at
        timestamptz updated_at
    }
    BOOKING {
        uuid id PK
        uuid user_id FK
        uuid show_id FK
        varchar booking_reference UK
        numeric total_amount
        varchar currency
        varchar status
        timestamptz payment_deadline
        timestamptz created_at
        timestamptz updated_at
    }
    BOOKING_SEAT {
        uuid id PK
        uuid booking_id FK
        uuid show_id FK
        uuid seat_id FK
        numeric price_paid
        varchar allocation_status
        timestamptz created_at
        timestamptz updated_at
    }
    SEAT_LOCK {
        uuid id PK
        uuid show_id FK
        uuid seat_id FK
        uuid user_id FK
        uuid lock_group_id
        timestamptz expires_at
        timestamptz created_at
        timestamptz updated_at
    }
    PAYMENT {
        uuid id PK
        uuid booking_id FK
        numeric amount
        varchar currency
        varchar provider
        varchar provider_reference UK
        varchar status
        timestamptz created_at
        timestamptz updated_at
    }
    TICKET {
        uuid id PK
        uuid booking_id FK_UK
        uuid ticket_code UK
        varchar status
        timestamptz validated_at
        timestamptz created_at
        timestamptz updated_at
    }
    REVIEW {
        uuid id PK
        uuid user_id FK
        uuid movie_id FK
        smallint rating
        text comment
        timestamptz created_at
        timestamptz updated_at
    }
    MOVIE_GENRE {
        uuid movie_id PK, FK
        uuid genre_id PK, FK
    }
```

## Entities, attributes, and types

All primary keys are generated UUIDs. Every entity has `created_at` and
`updated_at` (`timestamptz`).

| Entity / table | Attributes (PostgreSQL types) |
|---|---|
| UserAccount / `user_account` | `full_name varchar(120)`, `email varchar(254)`, `password_hash varchar(255)`, `phone_number varchar(30)`, `profile_image_url varchar(2048)`, `role varchar(20)`, `status varchar(20)` |
| Movie / `movie` | `title varchar(200)`, `description text`, `duration_minutes integer`, `language varchar(60)`, `release_date date`, `certification varchar(20)`, `poster_url varchar(2048)`, `status varchar(20)` |
| Genre / `genre` | `name varchar(60)` |
| Theatre / `theatre` | `name varchar(160)`, `city varchar(100)`, `address text`, `phone_number varchar(30)`, `time_zone varchar(60)`, `active boolean` |
| Screen / `screen` | `theatre_id uuid FK`, `name varchar(80)`, `screen_type varchar(20)`, `active boolean` |
| Seat / `seat` | `screen_id uuid FK`, `row_label varchar(5)`, `seat_number integer`, `category varchar(20)`, `active boolean` |
| MovieShow / `movie_show` | `movie_id uuid FK`, `screen_id uuid FK`, `starts_at/ends_at timestamptz`, `base_price numeric(10,2)`, `currency varchar(3)`, `status varchar(20)` |
| Booking / `booking` | `user_id/show_id uuid FK`, `booking_reference varchar(36)`, `total_amount numeric(10,2)`, `currency varchar(3)`, `status varchar(24)`, `payment_deadline timestamptz` |
| BookingSeat / `booking_seat` | `booking_id/show_id/seat_id uuid FK`, `price_paid numeric(10,2)`, `allocation_status varchar(16)` |
| SeatLock / `seat_lock` | `show_id/seat_id/user_id/lock_group_id uuid`, `expires_at timestamptz` |
| Payment / `payment` | `booking_id uuid FK`, `amount numeric(10,2)`, `currency varchar(3)`, `provider varchar(40)`, `provider_reference varchar(160)`, `status varchar(24)` |
| Ticket / `ticket` | `booking_id uuid FK`, `ticket_code uuid`, `status varchar(16)`, `validated_at timestamptz` |
| Review / `review` | `user_id/movie_id uuid FK`, `rating smallint`, `comment text` |
| MovieGenre / `movie_genre` | `movie_id/genre_id uuid FK`, composite primary key |

`DECIMAL` amounts use `numeric(10,2)`; instants are stored as `timestamptz`.
Java enums are stored by name in `varchar` columns with database `CHECK`
constraints, avoiding PostgreSQL enum migration friction.

## Relationships and JPA mapping

- Theatre 1:N Screen; Screen 1:N Seat and 1:N MovieShow.
- Movie 1:N MovieShow; Movie N:M Genre through `movie_genre`.
- UserAccount 1:N Booking, SeatLock, and Review; MovieShow 1:N Booking.
- Booking 1:N BookingSeat and Payment; Booking 0..1:1 Ticket.
- BookingSeat records the price at purchase time and references the show and
  physical seat. The same seat therefore remains reusable for other shows.
- Each `@ManyToOne` is lazy. Movie genres are lazy. The code intentionally
  avoids inverse collections and broad cascade deletes; references are
  explicitly deleted/restricted rather than silently erasing booking history.
- Movie reads that need genres use `MovieRepository` entity graphs; review
  history is pageable. Use purpose-built DTO projections/entity graphs for
  API read models instead of serializing JPA entities.

## Enums

| Enum | Values |
|---|---|
| `UserRole` | `CUSTOMER`, `ADMIN` |
| `UserStatus` | `ACTIVE`, `DISABLED` |
| `MovieStatus` | `DRAFT`, `PUBLISHED`, `ARCHIVED` |
| `ScreenType` | `STANDARD`, `IMAX`, `THREE_D`, `FOUR_DX`, `OTHER` |
| `SeatCategory` | `STANDARD`, `PREMIUM`, `RECLINER` |
| `ShowStatus` | `SCHEDULED`, `CANCELLED`, `COMPLETED` |
| `BookingStatus` | `PENDING_PAYMENT`, `CONFIRMED`, `PAYMENT_FAILED`, `CANCELLED`, `EXPIRED` |
| `SeatAllocationStatus` | `CONFIRMED`, `RELEASED` |
| `PaymentStatus` | `INITIATED`, `PENDING`, `SUCCEEDED`, `FAILED`, `REFUNDED`, `PARTIALLY_REFUNDED` |
| `TicketStatus` | `ISSUED`, `USED`, `VOID` |

## Constraints, indexes, and business invariants

- A screen name is unique within its theatre; physical row/seat labels are
  unique within a screen.
- `uk_confirmed_show_seat` is a PostgreSQL partial unique index on
  `(show_id, seat_id)` for `CONFIRMED` booking-seat allocations. A cancelled
  booking must release its allocations in the same transaction.
- A seat lock is unique per `(show_id, seat_id)`. Locks are live only while
  `expires_at > now()`; expired rows can be deleted by a scheduled cleanup.
  `SeatLockRepository.acquireIfAvailable` uses an atomic PostgreSQL upsert so
  concurrent users cannot both acquire the same unexpired lock.
- Booking-seat composite foreign keys guarantee its show matches the booking's
  show. Database triggers ensure the seat's screen is the show's screen for
  both booking allocations and locks.
- A ticket can only be issued for a confirmed booking.
- A database trigger rejects confirming a booking without a successful payment
  of the exact booking amount and currency, and protects that payment while the
  booking remains confirmed. Payment verification and booking confirmation
  must be performed in one transaction, recording success before confirmation.
- Foreign keys default to restrictive deletion for history-bearing rows;
  only the movie-genre join and disposable seat locks cascade.
- Indexes support city/title lookup, show schedules, user booking history,
  active allocations, lock expiry, payment history, and movie reviews.

## JPA repositories and API boundary

Repositories extending `JpaRepository` are under
`backend/src/main/java/com/movieticket/repository`. Entities are persistence
models only; REST controllers should accept/return request and response DTOs.
No controllers, DTO endpoints, or authentication implementation are included
in this database-design step.
