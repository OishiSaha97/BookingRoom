<<<<<<< HEAD
# CampusBook Basic

A room booking system where students find a free room, book a time slot, and an admin approves the request.

**No Docker and no Flyway** — the Spring Boot backend (connected to MongoDB Atlas) and the Angular frontend run directly on your machine.

## Tech Stack

- **Backend**: Java 21, Spring Boot 3.4.5, Spring Web, Spring Security (JWT + BCrypt), Spring Data MongoDB, Bean Validation, springdoc-openapi
- **Database**: MongoDB Atlas (`campusbook` database); in-memory `mongo-java-server` for automated tests
- **Frontend**: Angular 19.2, standalone components, Angular Material, Reactive Forms (Node 22 LTS)
- **CI**: GitHub Actions (`.github/workflows/ci.yml`)

## Prerequisites

- Java 21 (`JAVA_HOME` pointing to JDK 21)
- Maven 3.9+ (or use the included Maven Wrapper `./mvnw` / `.\mvnw.cmd`)
- Node.js 22 LTS (`nvm use 22.14.0` if using nvm)
- A MongoDB Atlas cluster (or local MongoDB instance)

## How to Run Locally

### 1. Configure local backend secrets

Copy `backend/src/main/resources/application-local.example.yml` to `backend/src/main/resources/application-local.yml` (ignored by Git) and fill in:
- your MongoDB connection URI (`spring.data.mongodb.uri`)
- a random JWT secret (at least 32 characters)
- initial admin email and password

### 2. Start the backend (port 8080)

```bash
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
# On Windows PowerShell:
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
# (Or replace ./mvnw with mvn if Maven is installed globally)
```

Useful backend URLs:
- Health check: http://localhost:8080/actuator/health
- Swagger UI: http://localhost:8080/swagger-ui.html

### 3. Start the frontend (port 4200)

```bash
cd frontend
npm install
npm start
```

Open http://localhost:4200 (`proxy.conf.json` forwards `/api` requests to `http://localhost:8080`).

## Running Automated Tests

Backend (uses in-memory MongoDB server, no live database required):
```bash
cd backend
./mvnw -B verify
# or: mvn -B verify
```

Frontend:
```bash
cd frontend
npm ci
npm test -- --watch=false --browsers=ChromeHeadless
npm run build
```

## Notes on Database & Auth (Basic Version)

- Collections and unique indexes are managed automatically by Spring Data MongoDB (`auto-index-creation: true`).
- JWT access tokens are stored in `localStorage` and valid for 2 hours without refresh tokens.

## Architecture Overview

```text
Angular 19 Frontend (http://localhost:4200)
   │  /api/* (proxied via proxy.conf.json, JWT Bearer interceptor)
   ▼
Spring Boot 3.4.5 REST API (http://localhost:8080)
   ├── SecurityConfig + JwtAuthFilter (stateless JWT, BCrypt, RBAC: USER / ADMIN)
   ├── Controllers -> Services (BookingValidator BR-1..BR-11, RoomService, AdminUserService)
   └── Spring Data MongoDB -> MongoDB Atlas (or local mongo-java-server in tests)
```

## API Overview

- **Auth & Profile**: `POST /api/auth/register`, `POST /api/auth/login`, `GET/PUT /api/users/me`, `PUT /api/users/me/password`
- **Rooms**: `GET /api/rooms` (search/filter/sort/pagination), `GET /api/rooms/{id}`, `GET /api/rooms/{id}/availability`, `GET /api/rooms/{id}/photo`, plus Admin `POST/PUT/PATCH/DELETE` & photo upload
- **Bookings & Dashboard**: `POST /api/bookings`, `GET /api/bookings/my`, `GET /api/bookings/{id}`, `PATCH /api/bookings/{id}/cancel`, `GET /api/dashboard/me`
- **Admin**: `GET /api/admin/dashboard`, `GET /api/admin/bookings`, `PATCH /api/admin/bookings/{id}/approve`, `PATCH /api/admin/bookings/{id}/reject`, `GET /api/admin/users`, `PATCH /api/admin/users/{id}/enabled`

Full interactive docs are available at `http://localhost:8080/swagger-ui.html` when the backend is running.

## Coverage Report (JaCoCo)

Running `./mvnw -B verify` generates a JaCoCo report at `backend/target/site/jacoco/index.html` and enforces at least 60% line coverage in `com.campusbook.service`.

## Deploy to Render

This repository includes a `render.yaml` Blueprint and `backend/Dockerfile` for deploying to Render:

1. Push the repository to GitHub (without `application-local.yml`).
2. In the Render Dashboard, choose **New + -> Blueprint** and connect your repository.
3. Fill in the prompted environment variables on `campusbook-backend`:
   - `SPRING_DATA_MONGODB_URI`: your MongoDB Atlas connection string
   - `APP_ADMIN_PASSWORD`: initial admin password
   - `APP_CORS_ALLOWED_ORIGINS_0`: your Render frontend URL (e.g. `https://campusbook-frontend.onrender.com`)
4. If Render assigns a custom suffix to your backend URL, update the `/api/*` rewrite destination on `campusbook-frontend` (in `render.yaml` or Render **Redirects/Rewrites**).

## Design Decisions & Limitations

- **No Flyway (Docker for Render)**: Local development runs directly with JDK 21, Node 22, and MongoDB; `backend/Dockerfile` + `render.yaml` are provided for Render deployment. Automated backend tests run against pure-Java in-memory `mongo-java-server`.
- **No refresh tokens**: Uses 2-hour stateless JWT access tokens.
- **No distributed row locking**: Overlap checks run in `BookingValidator` against MongoDB queries.
- **Next ideas**: Refresh tokens, email notifications on approval/rejection, recurring bookings, and ICS calendar export.
=======
# BookingRoom
>>>>>>> 60087108cccd51c432bcdae341ee5108a6697a4f
