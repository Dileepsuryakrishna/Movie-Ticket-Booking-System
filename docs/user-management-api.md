# Authentication and User Management API

Base URL: `http://localhost:8080`. All protected routes require
`Authorization: Bearer <accessToken>`. Access tokens are HS256 JWTs with a
15-minute default lifetime. Set `JWT_SECRET_BASE64` to a random Base64-encoded
secret of at least 32 bytes before starting the backend. The account status and
role are reloaded from PostgreSQL for each authenticated request, so disabling
an account takes effect immediately.

## Endpoints

| Method | Path | Access | Success |
|---|---|---|---|
| POST | `/api/auth/register` | Public | `201` with access token and safe user DTO |
| POST | `/api/auth/login` | Public | `200` with access token and safe user DTO |
| POST | `/api/auth/logout` | Authenticated | `204`; client discards its stateless token |
| GET | `/api/auth/me` | Authenticated | `200` current user's safe profile |
| GET | `/api/users/me` | Authenticated | `200` current user's profile |
| PUT | `/api/users/me` | Authenticated | `200` updated profile |
| GET | `/api/users/{id}` | ADMIN | `200` user profile |
| GET | `/api/admin/users` | ADMIN | `200` paged users; optional `search`, `page`, `size`, `sort` |
| PATCH | `/api/admin/users/{id}/status` | ADMIN | `200` updated user |
| GET | `/api/users/me/bookings` | Authenticated | `200` paged booking summaries |

Errors use `application/problem+json`: invalid input/UUID is `400`, missing user
is `404`, duplicate email is `409`, missing/invalid token is `401`, and
insufficient role is `403`.

## Request examples

Register:

```json
{
  "fullName": "Movie Customer",
  "email": "customer@example.com",
  "password": "secure-password-123",
  "phoneNumber": "+1 555 0100"
}
```

Login:

```json
{
  "email": "customer@example.com",
  "password": "secure-password-123"
}
```

Update own profile (other fields such as ID, password hash, role, and status
are not accepted as update properties):

```json
{
  "fullName": "Updated Name",
  "email": "updated@example.com",
  "phoneNumber": "+1 555 0100",
  "profileImageUrl": "https://example.com/profile.png"
}
```

Change account status:

```json
{
  "status": "DISABLED"
}
```

The user DTO includes ID, full name, email, phone, profile image URL, role,
status, and creation time. Password hashes are never serialized. Public
registration always assigns `CUSTOMER`; clients cannot grant themselves an
admin role.

## Postman quick check

1. Start PostgreSQL and the backend using the root README instructions.
2. Create a Postman environment with `baseUrl` = `http://localhost:8080`.
3. Send the register request above to `POST {{baseUrl}}/api/auth/register`.
   Save `accessToken` from the response as the environment variable `token`.
4. For protected requests, select **Bearer Token** and use `{{token}}`.
5. Test `GET {{baseUrl}}/api/users/me`, then update with
   `PUT {{baseUrl}}/api/users/me`.
6. To test ADMIN endpoints, promote a test account directly in a trusted
   development database (`UPDATE user_account SET role = 'ADMIN' WHERE email =
   'customer@example.com'`), then log in again and replace `token`. Never expose
   an admin promotion endpoint to public users.
7. Check `GET {{baseUrl}}/api/admin/users`; a CUSTOMER token should receive
   `403`, while the ADMIN token should receive `200`.

`/api/users/me/bookings` uses existing booking, show, theatre, seat, and ticket
data. It is read-only and does not create bookings or initiate payments.

Logout is stateless: the endpoint confirms the client logout request, but the
JWT remains valid until its short expiry. The client must discard its token;
the account role and active status are still checked against the database on
every request.
