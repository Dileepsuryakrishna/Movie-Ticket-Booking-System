# REST API reference

Base URL: `http://localhost:8080`. Protected operations require `Authorization: Bearer <accessToken>`. Catalog, venue, show, and show-seat `GET` endpoints are public; writes require `ADMIN`. Booking, payment, account, and ticket endpoints require a token. Ticket validation, refunds, and `/api/admin/**` require `ADMIN`.

## Authentication and account

| Method | Path | Access |
|---|---|---|
| POST | `/api/auth/register` | Public |
| POST | `/api/auth/login` | Public |
| POST | `/api/auth/logout` | Authenticated (client discards the stateless token) |
| GET | `/api/auth/me` | Authenticated |
| GET, PUT | `/api/users/me` | Authenticated |
| GET | `/api/users/me/bookings` | Authenticated |
| GET | `/api/users/{id}` | ADMIN |
| GET | `/api/admin/users?search={term}` | ADMIN |
| PATCH | `/api/admin/users/{id}/status` | ADMIN; body `{"status":"ACTIVE"}` or `{"status":"DISABLED"}` |

## Movies, genres, venues, and shows

| Method | Path | Notes |
|---|---|---|
| GET | `/api/movies?q={text}&genre={name}&language={name}&availability=now-showing\|upcoming` | Search and filters can be combined |
| GET | `/api/movies/search?q={text}&genre={name}&language={name}` | Search endpoint |
| GET | `/api/movies/now-showing`, `/api/movies/upcoming`, `/api/movies/{id}` | Public catalog |
| POST, PUT, DELETE | `/api/movies`, `/api/movies/{id}` | ADMIN |
| GET | `/api/genres` | Public |
| POST, PUT, DELETE | `/api/genres`, `/api/genres/{id}` | ADMIN |
| GET | `/api/theatres?city={city}`, `/api/theatres/{id}`, `/api/theatres/city/{city}` | Public |
| POST, PUT, DELETE | `/api/theatres`, `/api/theatres/{id}` | ADMIN |
| GET, POST | `/api/theatres/{theatreId}/screens` | POST is ADMIN |
| PUT, DELETE | `/api/screens/{screenId}` | ADMIN |
| GET, POST | `/api/screens/{screenId}/seats` | POST is ADMIN |
| PUT, DELETE | `/api/seats/{seatId}` | ADMIN |
| GET | `/api/shows?movieId={id}&theatreId={id}&date=YYYY-MM-DD` | Optional filters |
| GET | `/api/shows/{id}`, `/api/movies/{movieId}/shows`, `/api/theatres/{theatreId}/shows` | Public |
| POST, PUT, DELETE | `/api/shows`, `/api/shows/{id}` | ADMIN |

## Seats, bookings, payments, and tickets

| Method | Path | Notes |
|---|---|---|
| GET | `/api/shows/{showId}/seats` | Authoritative availability: AVAILABLE, LOCKED, BOOKED |
| POST | `/api/bookings/lock-seats` | Authenticated; body `{"showId":"…","seatIds":["…"]}`; 5-minute hold |
| GET, DELETE | `/api/bookings/locks/{lockId}` | Hold owner only |
| POST | `/api/bookings` | Authenticated; body `{"showId":"…","lockId":"…","seatIds":["…"]}` |
| GET | `/api/bookings/my-bookings`, `/api/bookings/{id}` | Authenticated; owner or ADMIN |
| POST | `/api/bookings/{id}/cancel` | Authenticated; owner or ADMIN; before show start |
| POST | `/api/payments/initiate` | Body `{"bookingId":"…"}` |
| POST | `/api/payments/verify` | Body `{"paymentId":"…"}`; outcome determined server-side |
| GET | `/api/payments/{id}` | Payment owner or ADMIN |
| POST | `/api/payments/{id}/refund` | ADMIN |
| GET | `/api/tickets/{id}` | Ticket ID or booking ID; owner or ADMIN |
| GET | `/api/tickets/{bookingId}/qr`, `/api/tickets/{bookingId}/download` | Owner or ADMIN |
| POST | `/api/tickets/validate` | ADMIN; body `{"ticketCode":"…"}` |
| GET | `/api/admin/dashboard/stats` | ADMIN |

Payment is currently a server-side mock. `MOCK_PAYMENT_RESULT=SUCCESS` or `FAILURE` selects the local test outcome. No real payment provider credentials are configured.
