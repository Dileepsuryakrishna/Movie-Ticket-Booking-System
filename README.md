# Movie Ticket Booking System

React/Vite frontend with a Spring Boot REST API and PostgreSQL database. The application includes catalog, venue, screen/seat, show, booking, seat-lock, mock payment, ticket, and admin workflows. The booking seat map is rendered with React Three Fiber.

## Requirements

- Java 24
- Node.js 22.12 or newer
- PostgreSQL 15 or newer, installed and running locally or remotely

Docker and Docker Compose are not used.

## Configuration

Create a PostgreSQL database and user, then set the backend environment variables shown in [`.env.example`](.env.example). Flyway applies the database migrations automatically at startup.

On a new, empty database, start the backend once to create all tables from the Flyway scripts in `backend/src/main/resources/db/migration`. Then run [`backend/src/main/resources/sample-data.sql`](backend/src/main/resources/sample-data.sql) in pgAdmin's Query Tool or with `psql -d movie_ticket_booking -f backend/src/main/resources/sample-data.sql`. It retains the original examples and adds 100 movies, 20 theatres, 60 screens, about 5,000 seats, and over 1,700 upcoming showtimes. The script can be rerun without duplicating its generated records. Create a user through the app's registration page; it intentionally does not insert a user with a placeholder password.

Do not run the Flyway migration files manually while Flyway is enabled. Flyway tracks applied migrations in its history table and creates the schema automatically when the backend starts.

In PowerShell, generate a JWT signing secret and configure the backend:

```powershell
$jwtBytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($jwtBytes)
$env:JWT_SECRET_BASE64 = [Convert]::ToBase64String($jwtBytes)
$rng.Dispose()
$env:DB_URL = 'jdbc:postgresql://localhost:5432/movie_ticket_booking'
$env:DB_USERNAME = 'movie_ticket'
$env:DB_PASSWORD = '<your-local-database-password>'
$env:MOCK_PAYMENT_RESULT = 'SUCCESS'
$env:FRONTEND_ORIGIN = 'http://localhost:5173'
```

For frontend configuration, copy the frontend setting from `.env.example` to `frontend/.env` if the API is not at `http://localhost:8080`.

## Run

Start the backend from the repository root:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-24'
Set-Location backend
.\mvnw.cmd spring-boot:run
```

In a second terminal:

```powershell
Set-Location frontend
npm install
npm run dev
```

The local mock payment outcome defaults to `SUCCESS`; set `MOCK_PAYMENT_RESULT=FAILURE` to exercise failed payments. Payment verification is server-side and does not accept a client-supplied success flag.

## Verification

```powershell
Set-Location backend
.\mvnw.cmd clean package

Set-Location ..\frontend
npm run build
```

See [database design](docs/database-design.md), [authentication/user API](docs/user-management-api.md), and the [REST API reference](docs/api-reference.md).
