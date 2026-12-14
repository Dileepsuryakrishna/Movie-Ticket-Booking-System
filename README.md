# Movie Ticket Booking System

## Stack

- Frontend: React, TypeScript, and Vite (`frontend/`)
- Backend: Java, Spring Boot, and Maven (`backend/`)
- Database: PostgreSQL (Docker Compose)

## Prerequisites

- Node.js 22.12 or newer
- Java 24
- Docker Desktop with Docker Compose

## Run locally

1. Start PostgreSQL from the project root:

   ```powershell
   docker compose up -d
   ```

2. Start the backend in a second terminal:

   ```powershell
   $env:JAVA_HOME = 'C:\Program Files\Java\jdk-24'
   Set-Location backend
   .\mvnw.cmd spring-boot:run
   ```

3. Start the frontend in another terminal:

   ```powershell
   Set-Location frontend
   npm run dev
   ```

The frontend and backend are scaffolds at this stage; application features will be added in the following development steps.

The database credentials in `compose.yaml` and the backend defaults are for local development only. Configure environment variables before using a non-local database.

See [docs/database-design.md](docs/database-design.md) for the database entities, ER diagram, constraints, and relationship design.
